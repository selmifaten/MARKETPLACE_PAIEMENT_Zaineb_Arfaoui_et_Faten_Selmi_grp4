package tn.tp.dev.espece.domain;

/** Système externe qui contrôle les espèces. Le domaine ignore s'il est réel ou simulé. */
public interface SystemeVerificationCaisse {

    ResultatVerification verifier(Montant montantDu, Montant montantRemis);
}
