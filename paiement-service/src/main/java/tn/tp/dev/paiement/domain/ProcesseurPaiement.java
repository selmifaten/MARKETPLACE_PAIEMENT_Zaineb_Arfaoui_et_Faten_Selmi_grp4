package tn.tp.dev.paiement.domain;

/**
 * Accès au microservice d'un type de paiement.
 * Une même tentativeId peut être transmise plusieurs fois : elle ne doit être traitée qu'une fois.
 */
public interface ProcesseurPaiement {

    TypePaiement type();

    /** @throws ProcesseurIndisponibleException si le microservice ne répond pas */
    ResultatTraitement traiter(DemandePaiement demande);
}
