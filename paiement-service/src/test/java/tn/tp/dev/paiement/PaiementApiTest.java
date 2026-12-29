package tn.tp.dev.paiement;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Scénarios du plan. Les autres microservices sont simulés, avec de vrais échanges REST, gRPC et Kafka. */
@SpringBootTest
@AutoConfigureMockMvc
@EmbeddedKafka(partitions = 1, topics = {"virement.demandes", "virement.resultats", "paiement.evenements"},
        bootstrapServersProperty = "spring.kafka.bootstrap-servers")
class PaiementApiTest {

    private static final EspeceServiceSimule ESPECE_SERVICE = new EspeceServiceSimule();
    private static final CarteServiceSimule CARTE_SERVICE = new CarteServiceSimule();

    @Autowired
    private MockMvc mvc;
    @Autowired
    private KafkaTemplate<String, String> kafka;
    @Autowired
    private EmbeddedKafkaBroker broker;

    @DynamicPropertySource
    static void adresses(DynamicPropertyRegistry proprietes) {
        proprietes.add("services.espece.url", ESPECE_SERVICE::url);
        proprietes.add("services.carte.adresse", CARTE_SERVICE::adresse);
    }

    @AfterAll
    static void arreter() {
        ESPECE_SERVICE.close();
        CARTE_SERVICE.close();
    }

    @Test
    void listeLesTypes() throws Exception {
        mvc.perform(get("/api/paiements/types")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    void sertLInterfaceGraphique() throws Exception {
        mvc.perform(get("/")).andExpect(forwardedUrl("index.html"));
        for (String fichier : new String[] {"index.html", "suivi.html", "style.css", "commun.js", "payer.js", "suivi.js"}) {
            mvc.perform(get("/" + fichier)).andExpect(status().isOk());
        }
    }

    @Test
    void especesAcceptees() throws Exception {
        String id = creerAvecType("ESPECES");
        confirmer(id, especes("150.000")).andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("ACCEPTE"));
    }

    @Test
    void especesInsuffisantes() throws Exception {
        String id = creerAvecType("ESPECES");
        confirmer(id, especes("100")).andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("REFUSE"))
                .andExpect(jsonPath("$.tentatives[0].motifRefus").value("MONTANT_INSUFFISANT"));
    }

    @Test
    void especeServiceEnPannePuisReconfirmation() throws Exception {
        String id = creerAvecType("ESPECES");
        ESPECE_SERVICE.repondre(500, "{}");
        confirmer(id, especes("150")).andExpect(status().isServiceUnavailable());
        mvc.perform(get("/api/paiements/" + id)).andExpect(jsonPath("$.statut").value("EN_VERIFICATION"));

        ESPECE_SERVICE.repondreNormalement();
        confirmer(id, especes("150")).andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("ACCEPTE"))
                .andExpect(jsonPath("$.tentatives.length()").value(1));
    }

    @Test
    void carteRefuseePuisEspeces() throws Exception {
        String id = creerAvecType("CARTE");
        confirmer(id, carte("4000000000009995")).andExpect(jsonPath("$.statut").value("REFUSE"));
        choisir(id, "ESPECES").andExpect(status().isOk());
        confirmer(id, especes("120")).andExpect(jsonPath("$.statut").value("ACCEPTE"));

        mvc.perform(get("/api/paiements/" + id))
                .andExpect(jsonPath("$.tentatives.length()").value(2))
                .andExpect(jsonPath("$.tentatives[0].statut").value("REFUSEE"))
                .andExpect(jsonPath("$.tentatives[1].statut").value("ACCEPTEE"));
    }

    @Test
    void carteMalFormeeNeCreePasDeTentative() throws Exception {
        String id = creerAvecType("CARTE");
        confirmer(id, carte("4242424242424241")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/paiements/" + id))
                .andExpect(jsonPath("$.statut").value("TYPE_CHOISI"))
                .andExpect(jsonPath("$.tentatives.length()").value(0));
    }

    @Test
    void virementEnVerification() throws Exception {
        String id = creerAvecType("VIREMENT");
        confirmer(id, "{\"iban\":\"TN5910006035183598478831\",\"titulaire\":\"Client Test\"}")
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.statut").value("EN_VERIFICATION"));
        choisir(id, "CARTE").andExpect(status().isConflict());

        JsonNode demande = attendre("virement.demandes", id);
        assertThat(demande.get("iban").asText()).isEqualTo("TN5910006035183598478831");
        assertThat(demande.get("montant").decimalValue()).isEqualByComparingTo("120");
        kafka.send("virement.resultats", id, "message illisible").get();
        kafka.send("virement.resultats", id, resultat("VirementValide", UUID.randomUUID().toString(), "T-1", null)).get();
        String valide = resultat("VirementValide", id, demande.get("tentativeId").asText(), null);
        kafka.send("virement.resultats", id, valide).get();
        kafka.send("virement.resultats", id, valide).get();

        JsonNode evenement = attendre("paiement.evenements", id);
        assertThat(evenement.get("type").asText()).isEqualTo("PaiementAccepte");
        assertThat(evenement.get("typePaiement").asText()).isEqualTo("VIREMENT");
        assertThat(evenement.get("montant").decimalValue()).isEqualByComparingTo("120");
        mvc.perform(get("/api/paiements/" + id)).andExpect(jsonPath("$.statut").value("ACCEPTE"))
                .andExpect(jsonPath("$.tentatives[0].referenceExterne").value("VIR-1"));
    }

    @Test
    void virementRejete() throws Exception {
        String id = creerAvecType("VIREMENT");
        confirmer(id, "{\"iban\":\"TN1408006000671012345678\",\"titulaire\":\"Client Test\"}")
                .andExpect(status().isAccepted());
        String tentative = attendre("virement.demandes", id).get("tentativeId").asText();
        kafka.send("virement.resultats", id,
                resultat("VirementRejete", id, tentative, "SOLDE_INSUFFISANT")).get();

        JsonNode evenement = attendre("paiement.evenements", id);
        assertThat(evenement.get("type").asText()).isEqualTo("PaiementRefuse");
        assertThat(evenement.get("motif").asText()).isEqualTo("SOLDE_INSUFFISANT");
        mvc.perform(get("/api/paiements/" + id)).andExpect(jsonPath("$.statut").value("REFUSE"));
    }

    @Test
    void annulationPubliee() throws Exception {
        String id = creer("CMD-" + UUID.randomUUID());
        mvc.perform(post("/api/paiements/" + id + "/annulation")).andExpect(status().isOk());
        assertThat(attendre("paiement.evenements", id).get("type").asText()).isEqualTo("PaiementAnnule");
    }

    /** Scénario 9 : la connexion gRPC doit se rétablir dès que carte-service redémarre. */
    @Test
    void carteServiceEnPannePuisReconfirmation() throws Exception {
        String id = creerAvecType("CARTE");
        CARTE_SERVICE.arreter();
        confirmer(id, carte("4242424242424242")).andExpect(status().isServiceUnavailable());
        confirmer(id, carte("4242424242424242")).andExpect(status().isServiceUnavailable());

        CARTE_SERVICE.demarrer();
        confirmer(id, carte("4242424242424242")).andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("ACCEPTE"))
                .andExpect(jsonPath("$.tentatives.length()").value(1));
    }

    private static String resultat(String type, String paiementId, String tentativeId, String motif) {
        return "{\"type\":\"%s\",\"paiementId\":\"%s\",\"tentativeId\":\"%s\",\"reference\":\"VIR-1\"%s}"
                .formatted(type, paiementId, tentativeId, motif == null ? "" : ",\"motifRefus\":\"" + motif + "\"");
    }

    /** Lit le topic depuis le début jusqu'au premier message de ce paiement. */
    private JsonNode attendre(String topic, String paiementId) throws Exception {
        try (Consumer<String, String> lecteur = new DefaultKafkaConsumerFactory<>(
                KafkaTestUtils.consumerProps(UUID.randomUUID().toString(), "true", broker),
                new StringDeserializer(), new StringDeserializer()).createConsumer()) {
            broker.consumeFromAnEmbeddedTopic(lecteur, topic);
            long fin = System.nanoTime() + Duration.ofSeconds(20).toNanos();
            while (System.nanoTime() < fin) {
                for (ConsumerRecord<String, String> r : lecteur.poll(Duration.ofMillis(200))) {
                    if (paiementId.equals(r.key())) {
                        return new ObjectMapper().readTree(r.value());
                    }
                }
            }
        }
        throw new AssertionError("Aucun message sur " + topic + " pour " + paiementId);
    }

    @Test
    void champsSelonLeType() throws Exception {
        String id = creer("CMD-" + UUID.randomUUID());
        mvc.perform(get("/api/paiements/" + id + "/champs")).andExpect(status().isConflict());
        choisir(id, "CARTE");
        mvc.perform(get("/api/paiements/" + id + "/champs")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nom").value("numeroCarte"));
    }

    @Test
    void unSeulPaiementActifParCommande() throws Exception {
        String commande = "CMD-" + UUID.randomUUID();
        String id = creer(commande);
        demanderCreation(commande, "120").andExpect(status().isConflict());

        mvc.perform(post("/api/paiements/" + id + "/annulation")).andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("ANNULE"));
        demanderCreation(commande, "120").andExpect(status().isCreated());

        mvc.perform(get("/api/paiements").param("commandeId", commande))
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void erreursDeRequete() throws Exception {
        demanderCreation("CMD-" + UUID.randomUUID(), "-5").andExpect(status().isBadRequest());
        mvc.perform(get("/api/paiements/" + UUID.randomUUID())).andExpect(status().isNotFound());
        mvc.perform(get("/api/paiements/pas-un-uuid")).andExpect(status().isBadRequest());
        choisir(creer("CMD-" + UUID.randomUUID()), "CHEQUE").andExpect(status().isBadRequest());
    }

    private String creerAvecType(String type) throws Exception {
        String id = creer("CMD-" + UUID.randomUUID());
        choisir(id, type).andExpect(status().isOk());
        return id;
    }

    private String creer(String commande) throws Exception {
        String json = demanderCreation(commande, "120").andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.id");
    }

    private ResultActions demanderCreation(String commande, String montant) throws Exception {
        return mvc.perform(post("/api/paiements").contentType(MediaType.APPLICATION_JSON).content(
                "{\"commandeId\":\"%s\",\"clientId\":\"CLI-1\",\"montant\":%s,\"devise\":\"TND\"}"
                        .formatted(commande, montant)));
    }

    private ResultActions choisir(String id, String type) throws Exception {
        return mvc.perform(put("/api/paiements/" + id + "/type").contentType(MediaType.APPLICATION_JSON)
                .content("{\"type\":\"" + type + "\"}"));
    }

    private ResultActions confirmer(String id, String corps) throws Exception {
        return mvc.perform(post("/api/paiements/" + id + "/confirmation")
                .contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private static String especes(String remis) {
        return "{\"nomPayeur\":\"Client Test\",\"montantRemis\":" + remis + "}";
    }

    private static String carte(String numero) {
        return "{\"numeroCarte\":\"%s\",\"titulaire\":\"Client Test\",\"expiration\":\"12/2030\",\"cvv\":\"123\"}"
                .formatted(numero);
    }
}
