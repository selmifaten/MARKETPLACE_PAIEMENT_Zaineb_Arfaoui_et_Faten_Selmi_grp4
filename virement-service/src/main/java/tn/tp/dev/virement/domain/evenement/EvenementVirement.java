package tn.tp.dev.virement.domain.evenement;

/** Résultat d'un virement, destiné à l'espace commun. */
public sealed interface EvenementVirement permits VirementValide, VirementRejete {

    String paiementId();

    String tentativeId();

    String reference();
}
