package tn.tp.dev.paiement.infrastructure.externe;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tn.tp.dev.paiement.domain.MotifRefus;
import tn.tp.dev.paiement.domain.TypePaiement;
import tn.tp.dev.paiement.domain.evenement.EvenementPaiement;
import tn.tp.dev.paiement.domain.evenement.PaiementAccepte;
import tn.tp.dev.paiement.domain.evenement.PaiementAnnule;
import tn.tp.dev.paiement.domain.evenement.PaiementRefuse;
import tn.tp.dev.paiement.domain.evenement.PublicateurEvenements;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Prévient les autres sous-domaines (Achat, Comptabilité, Livraison) sur paiement.evenements.
 * Le paiement est déjà enregistré : si Kafka est arrêté, l'événement est perdu et l'erreur est journalisée.
 */
@Component
class PublicateurEvenementsKafka implements PublicateurEvenements {

    private static final Logger log = LoggerFactory.getLogger(PublicateurEvenementsKafka.class);

    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper json;

    PublicateurEvenementsKafka(KafkaTemplate<String, String> kafka, ObjectMapper json) {
        this.kafka = kafka;
        this.json = json;
    }

    @Override
    public void publier(EvenementPaiement evenement) {
        try {
            kafka.send(TopicsConfig.EVENEMENTS, evenement.paiementId().toString(),
                            json.writeValueAsString(Message.de(evenement)))
                    .whenComplete((envoi, erreur) -> {
                        if (erreur != null) {
                            signalerPerte(evenement, erreur);
                        }
                    });
        } catch (KafkaException e) {
            signalerPerte(evenement, e);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void signalerPerte(EvenementPaiement evenement, Throwable erreur) {
        log.error("Événement non publié : {}", evenement, erreur);
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private record Message(String type, UUID paiementId, String commandeId, BigDecimal montant, String devise,
                           TypePaiement typePaiement, MotifRefus motif, Instant date) {

        static Message de(EvenementPaiement evenement) {
            return switch (evenement) {
                case PaiementAccepte a -> new Message("PaiementAccepte", a.paiementId(), a.commandeId(),
                        a.montant().valeur(), a.montant().devise(), a.type(), null, a.date());
                case PaiementRefuse r -> new Message("PaiementRefuse", r.paiementId(), r.commandeId(),
                        null, null, null, r.motif(), r.date());
                case PaiementAnnule a -> new Message("PaiementAnnule", a.paiementId(), a.commandeId(),
                        null, null, null, null, a.date());
            };
        }
    }
}
