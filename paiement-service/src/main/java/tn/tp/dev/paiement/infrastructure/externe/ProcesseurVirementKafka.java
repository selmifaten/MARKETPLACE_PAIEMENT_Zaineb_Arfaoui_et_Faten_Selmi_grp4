package tn.tp.dev.paiement.infrastructure.externe;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tn.tp.dev.paiement.domain.DemandePaiement;
import tn.tp.dev.paiement.domain.InformationsVirement;
import tn.tp.dev.paiement.domain.ProcesseurIndisponibleException;
import tn.tp.dev.paiement.domain.ProcesseurPaiement;
import tn.tp.dev.paiement.domain.ResultatTraitement;
import tn.tp.dev.paiement.domain.TypePaiement;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/** Publie VirementDemande. Le résultat reviendra plus tard sur virement.resultats. */
@Component
class ProcesseurVirementKafka implements ProcesseurPaiement {

    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper json;
    private final Duration delaiMax;

    ProcesseurVirementKafka(KafkaTemplate<String, String> kafka, ObjectMapper json,
                            @Value("${services.delai-max}") Duration delaiMax) {
        this.kafka = kafka;
        this.json = json;
        this.delaiMax = delaiMax;
    }

    @Override
    public TypePaiement type() {
        return TypePaiement.VIREMENT;
    }

    @Override
    public ResultatTraitement traiter(DemandePaiement demande) {
        InformationsVirement virement = (InformationsVirement) demande.informations();
        VirementDemande message = new VirementDemande(demande.paiementId(), demande.tentativeId().valeur(),
                demande.montant().valeur(), demande.montant().devise(), virement.iban(), virement.titulaire());
        try {
            kafka.send(TopicsConfig.VIREMENT_DEMANDES, demande.paiementId().toString(), json.writeValueAsString(message))
                    .get(delaiMax.toMillis(), TimeUnit.MILLISECONDS);
            return new ResultatTraitement.EnAttente();
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ProcesseurIndisponibleException(type(), e);
        } catch (Exception e) {
            throw new ProcesseurIndisponibleException(type(), e);
        }
    }

    private record VirementDemande(
            UUID paiementId, String tentativeId, BigDecimal montant, String devise, String iban, String titulaire) {
    }
}
