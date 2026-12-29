package tn.tp.dev.paiement.domain;

public enum MotifRefus {
    // Carte
    CARTE_INCONNUE,
    CARTE_BLOQUEE,
    CARTE_EXPIREE,
    CVV_INCORRECT,
    // Virement
    COMPTE_INCONNU,
    TITULAIRE_INCORRECT,
    // Carte et virement
    SOLDE_INSUFFISANT,
    // Espèces
    MONTANT_INSUFFISANT,
    PLAFOND_DEPASSE
}
