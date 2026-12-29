package tn.tp.dev.espece.domain;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

/** Racine de l'agrégat : un encaissement est décidé dès sa création et ne change plus. */
@Entity
@Table(name = "encaissement_especes")
public class EncaissementEspeces {

    @Id
    private UUID id;
    /** Unique : une même tentative ne peut pas être encaissée deux fois. */
    @Column(unique = true, nullable = false)
    private String tentativeId;
    private String nomPayeur;
    @Embedded
    @AttributeOverride(name = "valeur", column = @Column(name = "montant_du", precision = 19, scale = 3))
    @AttributeOverride(name = "devise", column = @Column(name = "devise_du", length = 3))
    private Montant montantDu;
    @Embedded
    @AttributeOverride(name = "valeur", column = @Column(name = "montant_remis", precision = 19, scale = 3))
    @AttributeOverride(name = "devise", column = @Column(name = "devise_remis", length = 3))
    private Montant montantRemis;
    /** Peut valoir zéro, donc ce n'est pas un {@link Montant}. Vide en cas de refus. */
    @Column(precision = 19, scale = 3)
    private BigDecimal monnaieRendue;
    @Enumerated(EnumType.STRING)
    private StatutEncaissement statut;
    @Enumerated(EnumType.STRING)
    private MotifRefus motifRefus;
    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "recu_numero")
    private Recu recu;

    protected EncaissementEspeces() {
        // requis par JPA
    }

    /** Réservé à {@link EncaissementFactory}. */
    EncaissementEspeces(DemandeEncaissement demande, ResultatVerification resultat) {
        this.id = UUID.randomUUID();
        this.tentativeId = demande.tentativeId();
        this.nomPayeur = demande.nomPayeur();
        this.montantDu = demande.montantDu();
        this.montantRemis = demande.montantRemis();
        switch (resultat) {
            case ResultatVerification.Accepte accepte -> encaisser();
            case ResultatVerification.Refuse refuse -> refuser(refuse.motif());
        }
    }

    private void encaisser() {
        BigDecimal monnaie = montantRemis.valeur().subtract(montantDu.valeur());
        if (monnaie.signum() < 0) {
            throw new IllegalStateException("Impossible d'encaisser moins que le montant dû");
        }
        this.monnaieRendue = monnaie;
        this.statut = StatutEncaissement.ENCAISSE;
        this.recu = new Recu(id);
    }

    private void refuser(MotifRefus motif) {
        this.motifRefus = motif;
        this.statut = StatutEncaissement.REFUSE;
    }

    public UUID getId() {
        return id;
    }

    public String getTentativeId() {
        return tentativeId;
    }

    public String getNomPayeur() {
        return nomPayeur;
    }

    public Montant getMontantDu() {
        return montantDu;
    }

    public Montant getMontantRemis() {
        return montantRemis;
    }

    public BigDecimal getMonnaieRendue() {
        return monnaieRendue;
    }

    public StatutEncaissement getStatut() {
        return statut;
    }

    public MotifRefus getMotifRefus() {
        return motifRefus;
    }

    public Recu getRecu() {
        return recu;
    }
}
