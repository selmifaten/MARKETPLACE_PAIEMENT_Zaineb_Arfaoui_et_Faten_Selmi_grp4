package tn.tp.dev.paiement.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** Un essai de règlement. Entité interne : on y accède uniquement par {@link Paiement}. */
@Entity
@Table(name = "tentative")
public class Tentative {

    @Id
    private String id;
    @Enumerated(EnumType.STRING)
    private TypePaiement type;
    @Enumerated(EnumType.STRING)
    private StatutTentative statut;
    private String referenceExterne;
    @Enumerated(EnumType.STRING)
    private MotifRefus motifRefus;
    private Instant dateDebut;
    private Instant dateFin;

    protected Tentative() {
        // requis par JPA
    }

    Tentative(TypePaiement type) {
        this.id = TentativeId.nouveau().valeur();
        this.type = type;
        this.statut = StatutTentative.EN_COURS;
        this.dateDebut = Instant.now();
    }

    void accepter(String reference) {
        this.statut = StatutTentative.ACCEPTEE;
        this.referenceExterne = reference;
        this.dateFin = Instant.now();
    }

    void refuser(MotifRefus motif) {
        this.statut = StatutTentative.REFUSEE;
        this.motifRefus = motif;
        this.dateFin = Instant.now();
    }

    public boolean estEnCours() {
        return statut == StatutTentative.EN_COURS;
    }

    public TentativeId getId() {
        return new TentativeId(id);
    }

    public TypePaiement getType() {
        return type;
    }

    public StatutTentative getStatut() {
        return statut;
    }

    public String getReferenceExterne() {
        return referenceExterne;
    }

    public MotifRefus getMotifRefus() {
        return motifRefus;
    }

    public Instant getDateDebut() {
        return dateDebut;
    }

    public Instant getDateFin() {
        return dateFin;
    }
}
