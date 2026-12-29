package tn.tp.dev.carte.application;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import tn.tp.dev.carte.domain.AutorisationCarte;
import tn.tp.dev.carte.domain.AutorisationCarteFactory;
import tn.tp.dev.carte.domain.AutorisationCarteRepository;
import tn.tp.dev.carte.domain.DemandeAutorisation;
import tn.tp.dev.carte.domain.SystemeVerificationCarte;

@Service
public class AutorisationService {

    private final AutorisationCarteRepository repository;
    private final SystemeVerificationCarte banque;
    private final AutorisationCarteFactory factory = new AutorisationCarteFactory();

    public AutorisationService(AutorisationCarteRepository repository, SystemeVerificationCarte banque) {
        this.repository = repository;
        this.banque = banque;
    }

    /** Une tentative déjà traitée n'est pas autorisée à nouveau : son premier résultat est renvoyé. */
    public AutorisationCarte autoriser(DemandeAutorisation demande) {
        return repository.findByTentativeId(demande.tentativeId()).orElseGet(() -> traiter(demande));
    }

    private AutorisationCarte traiter(DemandeAutorisation demande) {
        var resultat = banque.verifier(demande);
        try {
            return repository.save(factory.creer(demande, resultat));
        } catch (DataIntegrityViolationException e) {
            // La même tentative vient d'être enregistrée par un appel simultané.
            return repository.findByTentativeId(demande.tentativeId()).orElseThrow(() -> e);
        }
    }

    public AutorisationCarte consulter(String tentativeId) {
        return repository.findByTentativeId(tentativeId)
                .orElseThrow(() -> new AutorisationIntrouvableException(tentativeId));
    }
}
