package tn.tp.dev.espece.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Preuve d'un encaissement. Entité interne : on y accède uniquement par {@link EncaissementEspeces}. */
@Entity
@Table(name = "recu")
public class Recu {

    @Id
    private String numero;
    private Instant dateEmission;

    protected Recu() {
        // requis par JPA
    }

    Recu(UUID encaissementId) {
        this.numero = "REC-" + encaissementId;
        this.dateEmission = Instant.now();
    }

    public String getNumero() {
        return numero;
    }

    public Instant getDateEmission() {
        return dateEmission;
    }
}
