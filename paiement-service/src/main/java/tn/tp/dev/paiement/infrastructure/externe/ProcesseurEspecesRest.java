package tn.tp.dev.paiement.infrastructure.externe;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tn.tp.dev.paiement.domain.DemandePaiement;
import tn.tp.dev.paiement.domain.InformationsEspeces;
import tn.tp.dev.paiement.domain.MotifRefus;
import tn.tp.dev.paiement.domain.ProcesseurIndisponibleException;
import tn.tp.dev.paiement.domain.ProcesseurPaiement;
import tn.tp.dev.paiement.domain.ResultatTraitement;
import tn.tp.dev.paiement.domain.TypePaiement;

import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.time.Duration;

/** Appelle espece-service en REST et traduit sa réponse dans le langage de l'espace commun. */
@Component
class ProcesseurEspecesRest implements ProcesseurPaiement {

    private final RestClient client;

    ProcesseurEspecesRest(RestClient.Builder builder,
                          @Value("${services.espece.url}") String url,
                          @Value("${services.delai-max}") Duration delaiMax) {
        JdkClientHttpRequestFactory requetes = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).connectTimeout(delaiMax).build());
        requetes.setReadTimeout(delaiMax);
        this.client = builder.baseUrl(url).requestFactory(requetes).build();
    }

    @Override
    public TypePaiement type() {
        return TypePaiement.ESPECES;
    }

    @Override
    public ResultatTraitement traiter(DemandePaiement demande) {
        InformationsEspeces especes = (InformationsEspeces) demande.informations();
        Requete requete = new Requete(demande.tentativeId().valeur(), especes.nomPayeur(),
                demande.montant().valeur(), especes.montantRemis().valeur(), demande.montant().devise());
        try {
            Reponse reponse = client.post().uri("/api/especes/encaissements")
                    .body(requete).retrieve().body(Reponse.class);
            return traduire(reponse);
        } catch (RestClientException e) {
            // Service arrêté, délai dépassé, erreur HTTP ou réponse illisible : le résultat est inconnu.
            throw new ProcesseurIndisponibleException(type(), e);
        }
    }

    private static ResultatTraitement traduire(Reponse reponse) {
        if (reponse != null && reponse.statut() == Statut.ENCAISSE && reponse.id() != null) {
            return new ResultatTraitement.Accepte(reponse.id());
        }
        if (reponse != null && reponse.statut() == Statut.REFUSE && reponse.motifRefus() != null) {
            return new ResultatTraitement.Refuse(reponse.motifRefus());
        }
        throw new RestClientException("Réponse incomplète de espece-service");
    }

    private record Requete(
            String tentativeId, String nomPayeur, BigDecimal montantDu, BigDecimal montantRemis, String devise) {
    }

    private record Reponse(String id, Statut statut, MotifRefus motifRefus) {
    }

    private enum Statut {
        ENCAISSE,
        REFUSE
    }
}
