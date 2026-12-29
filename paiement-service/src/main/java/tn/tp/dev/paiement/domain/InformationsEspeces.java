package tn.tp.dev.paiement.domain;

public record InformationsEspeces(String nomPayeur, Montant montantRemis) implements InformationsPaiement {

    public InformationsEspeces {
        if (nomPayeur == null || nomPayeur.isBlank() || nomPayeur.length() > 255) {
            throw new DonneeInvalideException("Le nom du payeur est obligatoire (255 caractères au plus)");
        }
        if (montantRemis == null) {
            throw new DonneeInvalideException("Le montant remis est obligatoire");
        }
    }

    @Override
    public TypePaiement type() {
        return TypePaiement.ESPECES;
    }
}
