package tn.tp.dev.carte.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Racine de l'agrégat : une autorisation est décidée dès sa création et ne change plus. */
@Entity
@Table(name = "autorisation_carte")
public class AutorisationCarte {

    @Id
    private UUID id;
    /** Unique : une même tentative ne peut pas être autorisée deux fois. */
    @Column(unique = true, nullable = false)
    private String tentativeId;
    @Embedded
    private NumeroCarteMasque numeroMasque;
    private String titulaire;
    @Embedded
    private Montant montant;
    @Enumerated(EnumType.STRING)
    private StatutAutorisation statut;
    private String numeroAutorisation;
    @Enumerated(EnumType.STRING)
    private MotifRefus motifRefus;
    private Instant date;

    protected AutorisationCarte() {
        // requis par JPA
    }

    /** Réservé à {@link AutorisationCarteFactory}. */
    AutorisationCarte(DemandeAutorisation demande, ResultatVerification resultat) {
        this.id = UUID.randomUUID();
        this.tentativeId = demande.tentativeId();
        this.numeroMasque = NumeroCarteMasque.de(demande.numeroCarte());
        this.titulaire = demande.titulaire();
        this.montant = demande.montant();
        this.date = Instant.now();
        switch (resultat) {
            case ResultatVerification.Accepte accepte -> {
                this.statut = StatutAutorisation.AUTORISEE;
                this.numeroAutorisation = "AUT-" + id;
            }
            case ResultatVerification.Refuse refuse -> {
                this.statut = StatutAutorisation.REFUSEE;
                this.motifRefus = refuse.motif();
            }
        }
    }

    public boolean estAutorisee() {
        return statut == StatutAutorisation.AUTORISEE;
    }

    public UUID getId() {
        return id;
    }

    public String getTentativeId() {
        return tentativeId;
    }

    public NumeroCarteMasque getNumeroMasque() {
        return numeroMasque;
    }

    public String getTitulaire() {
        return titulaire;
    }

    public Montant getMontant() {
        return montant;
    }

    public StatutAutorisation getStatut() {
        return statut;
    }

    public String getNumeroAutorisation() {
        return numeroAutorisation;
    }

    public MotifRefus getMotifRefus() {
        return motifRefus;
    }

    public Instant getDate() {
        return date;
    }
}
