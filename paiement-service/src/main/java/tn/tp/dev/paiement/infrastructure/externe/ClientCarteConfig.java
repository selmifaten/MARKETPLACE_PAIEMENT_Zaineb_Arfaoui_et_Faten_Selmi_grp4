package tn.tp.dev.paiement.infrastructure.externe;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ClientCarteConfig {

    /** Canal gRPC partagé vers carte-service, sans chiffrement car tout est local. */
    @Bean(destroyMethod = "shutdownNow")
    ManagedChannel canalCarte(@Value("${services.carte.adresse}") String adresse) {
        return ManagedChannelBuilder.forTarget(adresse).usePlaintext().build();
    }
}
