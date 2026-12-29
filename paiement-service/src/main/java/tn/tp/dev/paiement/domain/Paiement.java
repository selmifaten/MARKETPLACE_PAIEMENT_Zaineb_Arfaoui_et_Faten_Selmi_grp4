package tn.tp.dev.paiement.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.persistence.Version;
import tn.tp.dev.paiement.domain.evenement.EvenementPaiement;
import tn.tp.dev.paiement.domain.evenement.PaiementAccepte;
import tn.tp.dev.paiement.domain.evenement.PaiementAnnule;
import tn.tp.dev.paiement.domain.evenement.PaiementRefuse;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Racine de l'agrégat : toutes les règles de changement d'état sont ici. */
@Entity
@Table(name = "paiement")
public class Paiement {

    @Id
    private UUID id;
    /** Sécurité supplémentaire : une modification faite sans verrou sur une version dépassée est rejetée. */
    @Version
    private Long version;
    @Embedded
    private CommandeId commandeId;
    @Embedded
    private ClientId clientId;
    @Embedded
    private Montant montant;
    @Enumerated(EnumType.STRING)
    private TypePaiement type;
    @Enumerated(EnumType.STRING)
    private StatutPaiement statut;
    /** Vaut commandeId, ou null une fois annulé : la base garantit un seul paiement actif par commande. */
    @Column(unique = true)
    private String commandeActive;
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "paiement_id")
    @OrderColumn(name = "rang")
    private List<Tentative> tentatives = new ArrayList<>();
    private Instant dateCreation;
    private Instant dateConfirmation;
    @Transient
    private final List<EvenementPaiement> evenements = new ArrayList<>();

    protected Paiement() {
        // requis par JPA
    }

    /** Réservé à {@link PaiementFactory}. */
    Paiement(CommandeId commandeId, ClientId clientId, Montant montant) {
        this.id = UUID.randomUUID();
        this.commandeId = commandeId;
        this.clientId = clientId;
        this.montant = montant;
        this.statut = StatutPaiement.INITIE;
        this.commandeActive = commandeId.valeur();
        this.dateCreation = Instant.now();
    }

    public void choisirType(TypePaiement nouveauType) {
        if (nouveauType == null) {
            throw new DonneeInvalideException("Le type de paiement est obligatoire");
        }
        exigerStatut("choisir un type", StatutPaiement.INITIE, StatutPaiement.TYPE_CHOISI, StatutPaiement.REFUSE);
        this.type = nouveauType;
        this.statut = StatutPaiement.TYPE_CHOISI;
    }

    public void verifierConfirmable() {
        exigerStatut("confirmer", StatutPaiement.TYPE_CHOISI, StatutPaiement.EN_VERIFICATION);
    }

    /**
     * Lance la vérification. Après une panne, une nouvelle confirmation reprend la tentative
     * en cours au lieu d'en créer une autre : le client ne peut pas être débité deux fois.
     */
    public Tentative confirmer() {
        verifierConfirmable();
        if (statut == StatutPaiement.EN_VERIFICATION) {
            return tentatives.stream().filter(Tentative::estEnCours).findFirst().orElseThrow();
        }
        Tentative tentative = new Tentative(type);
        tentatives.add(tentative);
        this.statut = StatutPaiement.EN_VERIFICATION;
        this.dateConfirmation = tentative.getDateDebut();
        return tentative;
    }

    /** Un résultat reçu deux fois pour la même tentative est ignoré la seconde fois. */
    public void enregistrerResultat(TentativeId tentativeId, ResultatTraitement resultat) {
        Tentative tentative = tentatives.stream()
                .filter(t -> t.getId().equals(tentativeId))
                .findFirst()
                .orElseThrow(() -> new ActionInterditeException("Cette tentative n'appartient pas au paiement"));
        if (!tentative.estEnCours()) {
            return;
        }
        switch (resultat) {
            case ResultatTraitement.Accepte accepte -> {
                tentative.accepter(accepte.reference());
                this.statut = StatutPaiement.ACCEPTE;
                evenements.add(new PaiementAccepte(id, commandeId.valeur(), montant, type, tentative.getDateFin()));
            }
            case ResultatTraitement.Refuse refuse -> {
                tentative.refuser(refuse.motif());
                this.statut = StatutPaiement.REFUSE;
                evenements.add(new PaiementRefuse(id, commandeId.valeur(), refuse.motif(), tentative.getDateFin()));
            }
            case ResultatTraitement.EnAttente enAttente -> {
                // le paiement reste EN_VERIFICATION
            }
        }
    }

    public void annuler() {
        exigerStatut("annuler", StatutPaiement.INITIE, StatutPaiement.TYPE_CHOISI, StatutPaiement.REFUSE);
        this.statut = StatutPaiement.ANNULE;
        this.commandeActive = null;
        evenements.add(new PaiementAnnule(id, commandeId.valeur(), Instant.now()));
    }

    /** Renvoie les événements à publier et vide la liste. */
    public List<EvenementPaiement> retirerEvenements() {
        List<EvenementPaiement> aPublier = List.copyOf(evenements);
        evenements.clear();
        return aPublier;
    }

    private void exigerStatut(String action, StatutPaiement... autorises) {
        if (!List.of(autorises).contains(statut)) {
            throw new ActionInterditeException("Impossible de " + action + " : le paiement est " + statut);
        }
    }

    public UUID getId() {
        return id;
    }

    public CommandeId getCommandeId() {
        return commandeId;
    }

    public ClientId getClientId() {
        return clientId;
    }

    public Montant getMontant() {
        return montant;
    }

    public TypePaiement getType() {
        return type;
    }

    public StatutPaiement getStatut() {
        return statut;
    }

    public List<Tentative> getTentatives() {
        return List.copyOf(tentatives);
    }

    public Instant getDateCreation() {
        return dateCreation;
    }

    public Instant getDateConfirmation() {
        return dateConfirmation;
    }
}
