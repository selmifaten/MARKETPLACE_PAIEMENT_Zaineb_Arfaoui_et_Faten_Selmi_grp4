package tn.tp.dev.virement.domain;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Racine de l'agrégat : créé à la réception du message, décidé plus tard par la banque. */
@Entity
@Table(name = "ordre_virement")
public class OrdreVirement {

    @Id
    private UUID id;
    /** Unique : une même tentative ne crée jamais deux virements. */
    @Column(unique = true, nullable = false)
    private String tentativeId;
    @Embedded
    @AttributeOverride(name = "valeur", column = @Column(name = "iban_emetteur", length = 34))
    private Iban ibanEmetteur;
    @Embedded
    @AttributeOverride(name = "valeur", column = @Column(name = "iban_beneficiaire", length = 34))
    private Iban ibanBeneficiaire;
    private String titulaire;
    @Embedded
    private Montant montant;
    private String reference;
    @Enumerated(EnumType.STRING)
    private StatutVirement statut;
    @Enumerated(EnumType.STRING)
    private MotifRefus motifRefus;
    private Instant dateReception;
    private Instant dateDecision;

    protected OrdreVirement() {
        // requis par JPA
    }

    /** Réservé à {@link OrdreVirementFactory}. */
    OrdreVirement(DemandeVirement demande, Iban ibanBeneficiaire) {
        this.id = UUID.randomUUID();
        this.tentativeId = demande.tentativeId();
        this.ibanEmetteur = demande.ibanEmetteur();
        this.ibanBeneficiaire = ibanBeneficiaire;
        this.titulaire = demande.titulaire();
        this.montant = demande.montant();
        this.reference = "VIR-" + id;
        this.statut = StatutVirement.EN_VERIFICATION;
        this.dateReception = Instant.now();
    }

    public boolean estEnVerification() {
        return statut == StatutVirement.EN_VERIFICATION;
    }

    /** La décision de la banque est définitive. */
    public void decider(ResultatVerification resultat) {
        if (!estEnVerification()) {
            throw new IllegalStateException("Ce virement est déjà " + statut);
        }
        switch (resultat) {
            case ResultatVerification.Accepte accepte -> this.statut = StatutVirement.VALIDE;
            case ResultatVerification.Refuse refuse -> {
                this.statut = StatutVirement.REJETE;
                this.motifRefus = refuse.motif();
            }
        }
        this.dateDecision = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getTentativeId() {
        return tentativeId;
    }

    public Iban getIbanEmetteur() {
        return ibanEmetteur;
    }

    public Iban getIbanBeneficiaire() {
        return ibanBeneficiaire;
    }

    public String getTitulaire() {
        return titulaire;
    }

    public Montant getMontant() {
        return montant;
    }

    public String getReference() {
        return reference;
    }

    public StatutVirement getStatut() {
        return statut;
    }

    public MotifRefus getMotifRefus() {
        return motifRefus;
    }

    public Instant getDateReception() {
        return dateReception;
    }

    public Instant getDateDecision() {
        return dateDecision;
    }
}
