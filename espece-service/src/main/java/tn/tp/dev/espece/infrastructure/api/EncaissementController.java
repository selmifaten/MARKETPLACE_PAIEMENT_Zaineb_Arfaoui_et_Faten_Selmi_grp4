package tn.tp.dev.espece.infrastructure.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.tp.dev.espece.application.EncaissementService;

import java.util.UUID;

@RestController
@RequestMapping("/api/especes/encaissements")
class EncaissementController {

    private final EncaissementService service;

    EncaissementController(EncaissementService service) {
        this.service = service;
    }

    /** Un refus de la caisse n'est pas une erreur HTTP : la réponse est 200 avec le statut REFUSE. */
    @PostMapping
    EncaissementResponse encaisser(@RequestBody EncaisserRequest requete) {
        return EncaissementResponse.de(service.encaisser(requete.versDemande()));
    }

    @GetMapping("/{id}")
    EncaissementResponse consulter(@PathVariable UUID id) {
        return EncaissementResponse.de(service.consulter(id));
    }
}
