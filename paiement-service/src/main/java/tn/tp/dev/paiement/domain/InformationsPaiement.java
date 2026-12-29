package tn.tp.dev.paiement.domain;

/** Informations saisies par le client. Traduit la généralisation du use case. */
public sealed interface InformationsPaiement
        permits InformationsCarte, InformationsVirement, InformationsEspeces {

    TypePaiement type();
}
