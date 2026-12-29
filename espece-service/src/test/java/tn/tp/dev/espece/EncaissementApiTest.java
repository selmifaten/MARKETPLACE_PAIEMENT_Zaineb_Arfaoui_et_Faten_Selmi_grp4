package tn.tp.dev.espece;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class EncaissementApiTest {

    private static final String URL = "/api/especes/encaissements";

    @Autowired
    private MockMvc mvc;

    @Test
    void encaisseEtConsulteLeRecu() throws Exception {
        String id = id(encaisser(tentative(), "120", "150.000").andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("ENCAISSE")));

        mvc.perform(get(URL + "/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.monnaieRendue").value(30.0))
                .andExpect(jsonPath("$.recu.numero").isNotEmpty())
                .andExpect(jsonPath("$.recu.dateEmission").isNotEmpty());
    }

    @Test
    void refusEnregistre() throws Exception {
        encaisser(tentative(), "120", "100").andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("REFUSE"))
                .andExpect(jsonPath("$.motifRefus").value("MONTANT_INSUFFISANT"))
                .andExpect(jsonPath("$.recu").isEmpty());
    }

    @Test
    void uneTentativeRepeteeRenvoieLePremierResultat() throws Exception {
        String tentative = tentative();
        String premier = id(encaisser(tentative, "120", "150"));
        assertThat(id(encaisser(tentative, "120", "100").andExpect(jsonPath("$.statut").value("ENCAISSE"))))
                .isEqualTo(premier);
    }

    @Test
    void requetesSimultaneesPourLaMemeTentative() throws Exception {
        try (ExecutorService executeur = Executors.newFixedThreadPool(4)) {
            for (int i = 0; i < 100; i++) {
                String tentative = tentative();
                Callable<String> appel = () -> id(encaisser(tentative, "120", "150").andExpect(status().isOk()));
                Set<String> ids = new HashSet<>();
                for (Future<String> f : executeur.invokeAll(Collections.nCopies(4, appel))) {
                    ids.add(f.get());
                }
                assertThat(ids).hasSize(1);
            }
        }
    }

    @Test
    void erreursDeRequete() throws Exception {
        encaisser(tentative(), "-1", "100").andExpect(status().isBadRequest());
        encaisser("", "120", "150").andExpect(status().isBadRequest());
        encaisser(tentative(), "120", "null").andExpect(status().isBadRequest());
        mvc.perform(get(URL + "/" + UUID.randomUUID())).andExpect(status().isNotFound());
    }

    private static String tentative() {
        return UUID.randomUUID().toString();
    }

    private static String id(ResultActions reponse) throws Exception {
        return JsonPath.read(reponse.andReturn().getResponse().getContentAsString(), "$.id");
    }

    private ResultActions encaisser(String tentative, String du, String remis) throws Exception {
        return mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("""
                {"tentativeId":"%s","nomPayeur":"Client Test","montantDu":%s,"montantRemis":%s,"devise":"TND"}
                """.formatted(tentative, du, remis)));
    }
}
