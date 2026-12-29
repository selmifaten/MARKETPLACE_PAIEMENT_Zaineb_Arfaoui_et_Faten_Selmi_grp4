package tn.tp.dev.paiement.application;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tn.tp.dev.paiement.domain.ActionInterditeException;
import tn.tp.dev.paiement.domain.ChampASaisir;
import tn.tp.dev.paiement.domain.CommandeId;
import tn.tp.dev.paiement.domain.DemandePaiement;
import tn.tp.dev.paiement.domain.InformationsPaiement;
import tn.tp.dev.paiement.domain.InformationsPaiementFactory;
import tn.tp.dev.paiement.domain.Paiement;
import tn.tp.dev.paiement.domain.PaiementFactory;
import tn.tp.dev.paiement.domain.PaiementRepository;
import tn.tp.dev.paiement.domain.ResultatTraitement;
import tn.tp.dev.paiement.domain.StatutPaiement;
import tn.tp.dev.paiement.domain.Tentative;
import tn.tp.dev.paiement.domain.TentativeId;
import tn.tp.dev.paiement.domain.TypePaiement;
import tn.tp.dev.paiement.domain.evenement.EvenementPaiement;
import tn.tp.dev.paiement.domain.evenement.PublicateurEvenements;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

@Service
public class PaiementService {

    private final PaiementRepository repository;
    private final ProcesseurPaiementFactory processeurs;
    private final PublicateurEvenements publicateur;
    private final TransactionTemplate transaction;
    private final PaiementFactory paiementFactory = new PaiementFactory();
    private final InformationsPaiementFactory informationsFactory = new InformationsPaiementFactory();

    public PaiementService(PaiementRepository repository, ProcesseurPaiementFactory processeurs,
                           PublicateurEvenements publicateur, TransactionTemplate transaction) {
        this.repository = repository;
        this.processeurs = processeurs;
        this.publicateur = publicateur;
        this.transaction = transaction;
    }

    public Paiement creer(String commandeId, String clientId, BigDecimal montant, String devise) {
        Paiement paiement = paiementFactory.depuisCommande(commandeId, clientId, montant, devise);
        return transaction.execute(tx -> {
            boolean dejaActif = repository.findByCommandeId(paiement.getCommandeId()).stream()
                    .anyMatch(existant -> existant.getStatut() != StatutPaiement.ANNULE);
            if (dejaActif) {
                throw new ActionInterditeException("Cette commande a déjà un paiement");
            }
            return repository.save(paiement);
        });
    }

    public Paiement consulter(UUID id) {
        return repository.findById(id).orElseThrow(() -> new PaiementIntrouvableException(id));
    }

    public List<Paiement> parCommande(String commandeId) {
        return repository.findByCommandeId(new CommandeId(commandeId));
    }

    public Paiement choisirType(UUID id, TypePaiement type) {
        return modifier(id, paiement -> paiement.choisirType(type));
    }

    public List<ChampASaisir> champs(UUID id) {
        TypePaiement type = consulter(id).getType();
        if (type == null) {
            throw new ActionInterditeException("Aucun type de paiement n'est choisi");
        }
        return informationsFactory.champs(type);
    }

    /**
     * L'appel au microservice se fait hors transaction : la tentative est déjà enregistrée
     * s'il tombe en panne, et la base n'est pas bloquée pendant l'attente.
     */
    public Paiement confirmer(UUID id, Map<String, Object> saisie) {
        DemandePaiement demande = transaction.execute(tx -> {
            Paiement paiement = charger(id);
            paiement.verifierConfirmable();
            InformationsPaiement informations =
                    informationsFactory.creer(paiement.getType(), saisie, paiement.getMontant().devise());
            Tentative tentative = paiement.confirmer();
            repository.save(paiement);
            return new DemandePaiement(id, tentative.getId(), paiement.getMontant(), informations);
        });
        ResultatTraitement resultat = processeurs.pour(demande.informations().type()).traiter(demande);
        return enregistrerResultat(id, demande.tentativeId(), resultat);
    }

    /** Appelé après une confirmation, et plus tard par le consumer Kafka des virements. */
    public Paiement enregistrerResultat(UUID id, TentativeId tentativeId, ResultatTraitement resultat) {
        return modifier(id, paiement -> paiement.enregistrerResultat(tentativeId, resultat));
    }

    public Paiement annuler(UUID id) {
        return modifier(id, Paiement::annuler);
    }

    private Paiement charger(UUID id) {
        return repository.findByIdPourModification(id).orElseThrow(() -> new PaiementIntrouvableException(id));
    }

    /** Les événements ne sont publiés qu'une fois la transaction validée. */
    private Paiement modifier(UUID id, Consumer<Paiement> action) {
        List<EvenementPaiement> evenements = new ArrayList<>();
        Paiement resultat = transaction.execute(tx -> {
            Paiement paiement = charger(id);
            action.accept(paiement);
            evenements.addAll(paiement.retirerEvenements());
            return repository.save(paiement);
        });
        evenements.forEach(publicateur::publier);
        return resultat;
    }
}
