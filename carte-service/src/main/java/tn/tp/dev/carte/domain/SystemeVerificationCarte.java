package tn.tp.dev.carte.domain;

/** Système externe qui contrôle les cartes. Le domaine ignore s'il est réel ou simulé. */
public interface SystemeVerificationCarte {

    ResultatVerification verifier(DemandeAutorisation demande);
}
