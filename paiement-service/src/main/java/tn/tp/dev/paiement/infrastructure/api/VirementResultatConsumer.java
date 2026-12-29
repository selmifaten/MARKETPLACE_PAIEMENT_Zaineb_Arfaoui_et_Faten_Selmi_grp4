package tn.tp.dev.paiement.infrastructure.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tn.tp.dev.paiement.application.PaiementService;
import tn.tp.dev.paiement.domain.MotifRefus;
import tn.tp.dev.paiement.domain.ResultatTraitement;
import tn.tp.dev.paiement.domain.TentativeId;
import tn.tp.dev.paiement.infrastructure.externe.TopicsConfig;

import java.util.UUID;

/** Reçoit la réponse de virement-service, quelques secondes après la confirmation. */
@Component
class VirementResultatConsumer {

    private final PaiementService service;
    private final ObjectMapper json;

    VirementResultatConsumer(PaiementService service, ObjectMapper json) {
        this.service = service;
        this.json = json;
    }

    @KafkaListener(topics = TopicsConfig.VIREMENT_RESULTATS)
    void recevoir(String message) throws JsonProcessingException {
        VirementResultat resultat = json.readValue(message, VirementResultat.class);
        if (resultat.paiementId() == null || resultat.type() == null) {
            throw new IllegalArgumentException("Résultat de virement incomplet");
        }
        service.enregistrerResultat(resultat.paiementId(), new TentativeId(resultat.tentativeId()), resultat.traduire());
    }

    private record VirementResultat(
            String type, UUID paiementId, String tentativeId, String reference, MotifRefus motifRefus) {

        ResultatTraitement traduire() {
            return switch (type) {
                case "VirementValide" -> new ResultatTraitement.Accepte(reference);
                case "VirementRejete" -> new ResultatTraitement.Refuse(motifRefus);
                default -> throw new IllegalArgumentException("Type de résultat inconnu : " + type);
            };
        }
    }
}
