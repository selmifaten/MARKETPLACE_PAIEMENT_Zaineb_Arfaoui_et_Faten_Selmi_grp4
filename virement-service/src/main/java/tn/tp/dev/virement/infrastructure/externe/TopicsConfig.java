package tn.tp.dev.virement.infrastructure.externe;

import com.fasterxml.jackson.core.JsonProcessingException;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;
import tn.tp.dev.virement.domain.DonneeInvalideException;

@Configuration
public class TopicsConfig {

    public static final String DEMANDES = "virement.demandes";
    public static final String RESULTATS = "virement.resultats";

    @Bean
    NewTopic topicDemandes() {
        return TopicBuilder.name(DEMANDES).partitions(1).replicas(1).build();
    }

    @Bean
    NewTopic topicResultats() {
        return TopicBuilder.name(RESULTATS).partitions(1).replicas(1).build();
    }

    /** 10 nouveaux essais en cas de panne. Un message illisible est ignoré, pour ne pas bloquer les suivants. */
    @Bean
    DefaultErrorHandler gestionErreursKafka() {
        DefaultErrorHandler gestion = new DefaultErrorHandler(new FixedBackOff(2000, 10));
        gestion.addNotRetryableExceptions(JsonProcessingException.class, DonneeInvalideException.class);
        return gestion;
    }
}
