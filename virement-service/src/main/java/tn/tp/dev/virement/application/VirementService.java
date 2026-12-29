package tn.tp.dev.virement.application;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tn.tp.dev.virement.domain.DemandeVirement;
import tn.tp.dev.virement.domain.Iban;
import tn.tp.dev.virement.domain.OrdreVirement;
import tn.tp.dev.virement.domain.OrdreVirementFactory;
import tn.tp.dev.virement.domain.OrdreVirementRepository;
import tn.tp.dev.virement.domain.StatutVirement;
import tn.tp.dev.virement.domain.SystemeVerificationVirement;
import tn.tp.dev.virement.domain.evenement.EvenementVirement;
import tn.tp.dev.virement.domain.evenement.PublicateurVirement;
import tn.tp.dev.virement.domain.evenement.VirementRejete;
import tn.tp.dev.virement.domain.evenement.VirementValide;

@Service
public class VirementService {

    private final OrdreVirementRepository repository;
    private final SystemeVerificationVirement banque;
    private final PublicateurVirement publicateur;
    private final OrdreVirementFactory factory;

    public VirementService(OrdreVirementRepository repository, SystemeVerificationVirement banque,
                           PublicateurVirement publicateur,
                           @Value("${virement.iban-beneficiaire}") String ibanBeneficiaire) {
        this.repository = repository;
        this.banque = banque;
        this.publicateur = publicateur;
        this.factory = new OrdreVirementFactory(new Iban(ibanBeneficiaire));
    }

    /**
     * Kafka peut livrer deux fois le même message. Un virement déjà décidé n'est pas vérifié à nouveau,
     * mais son résultat est republié : le premier envoi a pu se perdre.
     */
    public void traiter(DemandeVirement demande) {
        OrdreVirement ordre = repository.findByTentativeId(demande.tentativeId())
                .orElseGet(() -> repository.save(factory.creer(demande)));
        if (ordre.estEnVerification()) {
            ordre.decider(banque.verifier(ordre));
            ordre = repository.save(ordre);
        }
        publicateur.publier(resultat(demande.paiementId(), ordre));
    }

    private static EvenementVirement resultat(String paiementId, OrdreVirement ordre) {
        return ordre.getStatut() == StatutVirement.VALIDE
                ? new VirementValide(paiementId, ordre.getTentativeId(), ordre.getReference())
                : new VirementRejete(paiementId, ordre.getTentativeId(), ordre.getReference(), ordre.getMotifRefus());
    }
}
