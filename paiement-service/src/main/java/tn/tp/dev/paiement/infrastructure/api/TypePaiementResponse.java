package tn.tp.dev.paiement.infrastructure.api;

import tn.tp.dev.paiement.domain.TypePaiement;

record TypePaiementResponse(TypePaiement type, String libelle) {

    static TypePaiementResponse de(TypePaiement type) {
        return new TypePaiementResponse(type, type.libelle());
    }
}
