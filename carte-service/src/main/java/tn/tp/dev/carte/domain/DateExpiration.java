package tn.tp.dev.carte.domain;

import java.time.DateTimeException;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

/** Mois et année. La carte reste valable jusqu'à la fin de ce mois. */
public record DateExpiration(YearMonth mois) {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("MM/yyyy");

    public DateExpiration {
        if (mois == null) {
            throw new DonneeInvalideException("La date d'expiration est obligatoire");
        }
    }

    public static DateExpiration lire(String texte) {
        try {
            return new DateExpiration(YearMonth.parse(texte, FORMAT));
        } catch (NullPointerException | DateTimeException e) {
            throw new DonneeInvalideException("La date d'expiration doit être au format MM/AAAA");
        }
    }

    public boolean estDepassee(YearMonth aujourdhui) {
        return mois.isBefore(aujourdhui);
    }
}
