package tn.tp.dev.virement;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "banque.delai=0s")
@EmbeddedKafka(partitions = 1, topics = {"virement.demandes", "virement.resultats"},
        bootstrapServersProperty = "spring.kafka.bootstrap-servers")
class VirementKafkaTest {

    @Autowired
    private KafkaTemplate<String, String> kafka;
    @Autowired
    private EmbeddedKafkaBroker broker;
    @Autowired
    private JdbcTemplate sql;

    /** Messages normaux, répété (scénario 10) et illisibles, dans un même flux. */
    @Test
    void traiteChaqueTentativeUneSeuleFois() throws Exception {
        String t1 = UUID.randomUUID().toString();
        String t2 = UUID.randomUUID().toString();
        envoyer(demande(t1, "TN5910006035183598478831"));
        envoyer("pas du json");
        envoyer(demande(UUID.randomUUID().toString(), "IBAN-FAUX"));
        envoyer(demande(t1, "TN5910006035183598478831"));
        envoyer(demande(t2, "TN1408006000671012345678"));

        List<JsonNode> resultats = lire(3);

        assertThat(resultats.get(0).get("type").asText()).isEqualTo("VirementValide");
        assertThat(resultats.get(0).get("tentativeId").asText()).isEqualTo(t1);
        assertThat(resultats.get(0).get("paiementId").asText()).isEqualTo("P-" + t1);
        assertThat(resultats.get(0).has("motifRefus")).isFalse();
        assertThat(resultats.get(1)).isEqualTo(resultats.get(0));
        assertThat(resultats.get(2).get("type").asText()).isEqualTo("VirementRejete");
        assertThat(resultats.get(2).get("motifRefus").asText()).isEqualTo("SOLDE_INSUFFISANT");
        assertThat(sql.queryForObject("select count(*) from ordre_virement", Integer.class)).isEqualTo(2);
    }

    private void envoyer(String message) throws Exception {
        kafka.send("virement.demandes", message).get();
    }

    private static String demande(String tentative, String iban) {
        return """
                {"paiementId":"P-%s","tentativeId":"%s","montant":120.000,"devise":"TND","iban":"%s","titulaire":"Client Test"}
                """.formatted(tentative, tentative, iban);
    }

    private List<JsonNode> lire(int nombre) throws Exception {
        List<JsonNode> messages = new ArrayList<>();
        try (Consumer<String, String> lecteur = new DefaultKafkaConsumerFactory<>(
                KafkaTestUtils.consumerProps("test", "true", broker),
                new StringDeserializer(), new StringDeserializer()).createConsumer()) {
            broker.consumeFromAnEmbeddedTopic(lecteur, "virement.resultats");
            for (ConsumerRecord<String, String> r : KafkaTestUtils.getRecords(lecteur, Duration.ofSeconds(30), nombre)) {
                assertThat(r.key()).startsWith("P-");
                messages.add(new ObjectMapper().readTree(r.value()));
            }
        }
        assertThat(messages).hasSize(nombre);
        return messages;
    }
}
