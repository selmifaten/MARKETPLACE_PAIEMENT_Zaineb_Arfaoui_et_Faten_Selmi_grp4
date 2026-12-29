package tn.tp.dev.virement.domain;

/** Système externe qui contrôle les virements. Le domaine ignore s'il est réel ou simulé. */
public interface SystemeVerificationVirement {

    ResultatVerification verifier(OrdreVirement ordre);
}
