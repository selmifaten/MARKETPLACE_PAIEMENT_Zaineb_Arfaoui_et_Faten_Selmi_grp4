package tn.tp.dev.paiement.infrastructure.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tn.tp.dev.paiement.application.PaiementService;
import tn.tp.dev.paiement.domain.ChampASaisir;
import tn.tp.dev.paiement.domain.Paiement;
import tn.tp.dev.paiement.domain.StatutPaiement;
import tn.tp.dev.paiement.domain.TypePaiement;

import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/paiements")
class PaiementController {

    private final PaiementService service;

    PaiementController(PaiementService service) {
        this.service = service;
    }

    @GetMapping("/types")
    List<TypePaiementResponse> types() {
        return Arrays.stream(TypePaiement.values()).map(TypePaiementResponse::de).toList();
    }

    @PostMapping
    ResponseEntity<PaiementResponse> creer(@RequestBody CreerPaiementRequest requete) {
        Paiement paiement = service.creer(
                requete.commandeId(), requete.clientId(), requete.montant(), requete.devise());
        return ResponseEntity.created(URI.create("/api/paiements/" + paiement.getId()))
                .body(PaiementResponse.de(paiement));
    }

    @GetMapping("/{id}")
    PaiementResponse consulter(@PathVariable UUID id) {
        return PaiementResponse.de(service.consulter(id));
    }

    @GetMapping
    List<PaiementResponse> parCommande(@RequestParam String commandeId) {
        return service.parCommande(commandeId).stream().map(PaiementResponse::de).toList();
    }

    @PutMapping("/{id}/type")
    PaiementResponse choisirType(@PathVariable UUID id, @RequestBody ChoisirTypeRequest requete) {
        return PaiementResponse.de(service.choisirType(id, requete.type()));
    }

    @GetMapping("/{id}/champs")
    List<ChampASaisir> champs(@PathVariable UUID id) {
        return service.champs(id);
    }

    /** 200 si le résultat est connu, 202 si la vérification continue (virement). */
    @PostMapping("/{id}/confirmation")
    ResponseEntity<PaiementResponse> confirmer(@PathVariable UUID id, @RequestBody InformationsRequest requete) {
        Paiement paiement = service.confirmer(id, requete.champs());
        HttpStatus code = paiement.getStatut() == StatutPaiement.EN_VERIFICATION
                ? HttpStatus.ACCEPTED : HttpStatus.OK;
        return ResponseEntity.status(code).body(PaiementResponse.de(paiement));
    }

    @PostMapping("/{id}/annulation")
    PaiementResponse annuler(@PathVariable UUID id) {
        return PaiementResponse.de(service.annuler(id));
    }
}
