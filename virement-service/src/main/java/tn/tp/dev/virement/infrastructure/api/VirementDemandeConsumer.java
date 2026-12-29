package tn.tp.dev.virement.infrastructure.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tn.tp.dev.virement.application.VirementService;
import tn.tp.dev.virement.domain.DemandeVirement;
import tn.tp.dev.virement.domain.Iban;
import tn.tp.dev.virement.domain.Montant;
import tn.tp.dev.virement.infrastructure.externe.TopicsConfig;

import java.math.BigDecimal;

@Component
class VirementDemandeConsumer {

    private final VirementService service;
    private final ObjectMapper json;

    VirementDemandeConsumer(VirementService service, ObjectMapper json) {
        this.service = service;
        this.json = json;
    }

    @KafkaListener(topics = TopicsConfig.DEMANDES)
    void recevoir(String message) throws JsonProcessingException {
        VirementDemande demande = json.readValue(message, VirementDemande.class);
        service.traiter(new DemandeVirement(demande.paiementId(), demande.tentativeId(),
                new Montant(demande.montant(), demande.devise()), new Iban(demande.iban()), demande.titulaire()));
    }

    private record VirementDemande(String paiementId, String tentativeId, BigDecimal montant, String devise,
                                   String iban, String titulaire) {
    }
}
