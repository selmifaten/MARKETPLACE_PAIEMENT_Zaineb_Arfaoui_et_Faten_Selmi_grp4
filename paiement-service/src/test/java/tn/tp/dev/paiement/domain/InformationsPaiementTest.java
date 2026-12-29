package tn.tp.dev.paiement.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InformationsPaiementTest {

    private final InformationsPaiementFactory factory = new InformationsPaiementFactory();

    private static Map<String, Object> carte() {
        return new HashMap<>(Map.of("numeroCarte", "4242 4242 4242 4242", "titulaire", "Client Test",
                "expiration", "12/2030", "cvv", "123"));
    }

    @Test
    void carteValideEtMasqueeDansLesLogs() {
        InformationsPaiement infos = factory.creer(TypePaiement.CARTE, carte(), "TND");

        assertThat(((InformationsCarte) infos).numeroCarte()).isEqualTo("4242424242424242");
        assertThat(infos.toString()).contains("4242").doesNotContain("42424242").doesNotContain("123");
    }

    @ParameterizedTest
    @ValueSource(strings = {"4242424242424241", "42", "", "abcdabcdabcdabcd"})
    void numeroDeCarteInvalide(String numero) {
        Map<String, Object> saisie = carte();
        saisie.put("numeroCarte", numero);
        assertThatThrownBy(() -> factory.creer(TypePaiement.CARTE, saisie, "TND"))
                .isInstanceOf(DonneeInvalideException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"titulaire", "expiration", "cvv", "numeroCarte"})
    void champDeCarteManquant(String champ) {
        Map<String, Object> saisie = carte();
        saisie.remove(champ);
        assertThatThrownBy(() -> factory.creer(TypePaiement.CARTE, saisie, "TND"))
                .isInstanceOf(DonneeInvalideException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"TN5910006035183598478831", "TN1408006000671012345678", "TN59 1420 7207 1007 0712 9648"})
    void ibanValide(String iban) {
        assertThat(factory.creer(TypePaiement.VIREMENT, Map.of("iban", iban, "titulaire", "Client Test"), "TND"))
                .isInstanceOf(InformationsVirement.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"TN5810006035183598478831", "TN59", ""})
    void ibanInvalide(String iban) {
        assertThatThrownBy(() -> factory.creer(TypePaiement.VIREMENT,
                Map.of("iban", iban, "titulaire", "Client Test"), "TND"))
                .isInstanceOf(DonneeInvalideException.class);
    }

    @Test
    void chaqueTypeDecritSesChamps() {
        for (TypePaiement type : TypePaiement.values()) {
            assertThat(factory.champs(type)).isNotEmpty();
        }
    }

    @Test
    void montantNormaliseALaDevise() {
        assertThat(new Montant(new BigDecimal("120"), "TND")).isEqualTo(new Montant(new BigDecimal("120.000"), "TND"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "1.0001", "1E+999999999"})
    void montantInvalide(String valeur) {
        assertThatThrownBy(() -> new Montant(new BigDecimal(valeur), "TND"))
                .isInstanceOf(DonneeInvalideException.class);
    }

    @Test
    void deviseInvalide() {
        assertThatThrownBy(() -> new Montant(BigDecimal.TEN, "???")).isInstanceOf(DonneeInvalideException.class);
        assertThatThrownBy(() -> new Montant(BigDecimal.TEN, null)).isInstanceOf(DonneeInvalideException.class);
    }
}
