package tn.tp.dev.virement.infrastructure.externe;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tn.tp.dev.virement.domain.MotifRefus;
import tn.tp.dev.virement.domain.evenement.EvenementVirement;
import tn.tp.dev.virement.domain.evenement.PublicateurVirement;
import tn.tp.dev.virement.domain.evenement.VirementRejete;
import tn.tp.dev.virement.domain.evenement.VirementValide;

import java.util.concurrent.TimeUnit;

@Component
class PublicateurVirementKafka implements PublicateurVirement {

    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper json;

    PublicateurVirementKafka(KafkaTemplate<String, String> kafka, ObjectMapper json) {
        this.kafka = kafka;
        this.json = json;
    }

    /** Attend la confirmation de Kafka : en cas d'échec, le message d'origine sera traité à nouveau. */
    @Override
    public void publier(EvenementVirement evenement) {
        Message message = switch (evenement) {
            case VirementValide v ->
                    new Message("VirementValide", v.paiementId(), v.tentativeId(), v.reference(), null);
            case VirementRejete r ->
                    new Message("VirementRejete", r.paiementId(), r.tentativeId(), r.reference(), r.motifRefus());
        };
        try {
            kafka.send(TopicsConfig.RESULTATS, evenement.paiementId(), json.writeValueAsString(message))
                    .get(30, TimeUnit.SECONDS);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Publication interrompue", e);
        } catch (Exception e) {
            throw new IllegalStateException("Le résultat du virement n'a pas pu être publié", e);
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private record Message(
            String type, String paiementId, String tentativeId, String reference, MotifRefus motifRefus) {
    }
}
