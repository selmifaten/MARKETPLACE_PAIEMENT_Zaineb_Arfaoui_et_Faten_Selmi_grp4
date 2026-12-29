package tn.tp.dev.paiement.infrastructure.externe;

import io.grpc.ManagedChannel;
import io.grpc.StatusRuntimeException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tn.tp.dev.carte.grpc.AutorisationRequest;
import tn.tp.dev.carte.grpc.AutorisationResponse;
import tn.tp.dev.carte.grpc.CarteServiceGrpc;
import tn.tp.dev.paiement.domain.DemandePaiement;
import tn.tp.dev.paiement.domain.InformationsCarte;
import tn.tp.dev.paiement.domain.MotifRefus;
import tn.tp.dev.paiement.domain.ProcesseurIndisponibleException;
import tn.tp.dev.paiement.domain.ProcesseurPaiement;
import tn.tp.dev.paiement.domain.ResultatTraitement;
import tn.tp.dev.paiement.domain.TypePaiement;

import java.time.Duration;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.TimeUnit;

/** Appelle carte-service en gRPC et traduit sa réponse dans le langage de l'espace commun. */
@Component
class ProcesseurCarteGrpc implements ProcesseurPaiement {

    private static final DateTimeFormatter FORMAT_EXPIRATION = DateTimeFormatter.ofPattern("MM/yyyy");

    private final ManagedChannel canal;
    private final CarteServiceGrpc.CarteServiceBlockingStub client;
    private final Duration delaiMax;

    ProcesseurCarteGrpc(ManagedChannel canal, @Value("${services.delai-max}") Duration delaiMax) {
        this.canal = canal;
        // waitForReady : après une panne, l'appel attend la reconnexion (dans la limite du délai maximal).
        this.client = CarteServiceGrpc.newBlockingStub(canal).withWaitForReady();
        this.delaiMax = delaiMax;
    }

    @Override
    public TypePaiement type() {
        return TypePaiement.CARTE;
    }

    @Override
    public ResultatTraitement traiter(DemandePaiement demande) {
        InformationsCarte carte = (InformationsCarte) demande.informations();
        AutorisationRequest requete = AutorisationRequest.newBuilder()
                .setTentativeId(demande.tentativeId().valeur())
                .setMontantMillimes(demande.montant().valeur().movePointRight(3).longValueExact())
                .setDevise(demande.montant().devise())
                .setNumeroCarte(carte.numeroCarte())
                .setTitulaire(carte.titulaire())
                .setExpiration(carte.expiration().format(FORMAT_EXPIRATION))
                .setCvv(carte.cvv())
                .build();
        try {
            canal.resetConnectBackoff(); // sinon gRPC espace ses reconnexions jusqu'à 2 minutes
            AutorisationResponse reponse = client
                    .withDeadlineAfter(delaiMax.toMillis(), TimeUnit.MILLISECONDS)
                    .autoriserPaiement(requete);
            return reponse.getAutorisee()
                    ? new ResultatTraitement.Accepte(reponse.getNumeroAutorisation())
                    : new ResultatTraitement.Refuse(MotifRefus.valueOf(reponse.getMotifRefus()));
        } catch (StatusRuntimeException | IllegalArgumentException e) {
            // Service arrêté, délai dépassé, erreur gRPC ou motif inconnu : le résultat n'est pas utilisable.
            throw new ProcesseurIndisponibleException(type(), e);
        }
    }
}
