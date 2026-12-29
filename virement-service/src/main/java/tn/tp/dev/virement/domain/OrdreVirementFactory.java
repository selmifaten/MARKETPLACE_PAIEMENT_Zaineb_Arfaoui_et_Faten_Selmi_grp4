package tn.tp.dev.virement.domain;

public class OrdreVirementFactory {

    private final Iban ibanMarketplace;

    public OrdreVirementFactory(Iban ibanMarketplace) {
        this.ibanMarketplace = ibanMarketplace;
    }

    /** Crée un ordre EN_VERIFICATION du compte du client vers celui de la Marketplace. */
    public OrdreVirement creer(DemandeVirement demande) {
        return new OrdreVirement(demande, ibanMarketplace);
    }
}
