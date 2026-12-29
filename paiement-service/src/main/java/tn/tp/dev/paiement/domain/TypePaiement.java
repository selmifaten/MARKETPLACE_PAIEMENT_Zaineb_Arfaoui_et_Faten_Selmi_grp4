package tn.tp.dev.paiement.domain;

public enum TypePaiement {
    CARTE("Carte bancaire nationale"),
    VIREMENT("Virement"),
    ESPECES("Espèces");

    private final String libelle;

    TypePaiement(String libelle) {
        this.libelle = libelle;
    }

    public String libelle() {
        return libelle;
    }
}
