package tn.tp.dev.paiement.infrastructure.externe;

import com.fasterxml.jackson.core.JsonProcessingException;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;
import tn.tp.dev.paiement.application.PaiementIntrouvableException;
import tn.tp.dev.paiement.domain.ActionInterditeException;
import tn.tp.dev.paiement.domain.DonneeInvalideException;

@Configuration
public class TopicsConfig {

    public static final String VIREMENT_DEMANDES = "virement.demandes";
    public static final String VIREMENT_RESULTATS = "virement.resultats";
    public static final String EVENEMENTS = "paiement.evenements";

    @Bean
    NewTopic topicDemandes() {
        return topic(VIREMENT_DEMANDES);
    }

    @Bean
    NewTopic topicResultats() {
        return topic(VIREMENT_RESULTATS);
    }

    @Bean
    NewTopic topicEvenements() {
        return topic(EVENEMENTS);
    }

    private static NewTopic topic(String nom) {
        return TopicBuilder.name(nom).partitions(1).replicas(1).build();
    }

    /**
     * 10 nouveaux essais en cas de panne. Un message illisible ou qui vise un paiement inconnu
     * (base en mémoire vidée par un redémarrage) est ignoré, pour ne pas bloquer les suivants.
     */
    @Bean
    DefaultErrorHandler gestionErreursKafka() {
        DefaultErrorHandler gestion = new DefaultErrorHandler(new FixedBackOff(1000, 10));
        gestion.addNotRetryableExceptions(JsonProcessingException.class, IllegalArgumentException.class,
                DonneeInvalideException.class, PaiementIntrouvableException.class, ActionInterditeException.class);
        return gestion;
    }
}
