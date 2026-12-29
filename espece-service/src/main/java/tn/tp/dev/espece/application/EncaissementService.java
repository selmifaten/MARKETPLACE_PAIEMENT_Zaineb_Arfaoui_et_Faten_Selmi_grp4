package tn.tp.dev.espece.application;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import tn.tp.dev.espece.domain.DemandeEncaissement;
import tn.tp.dev.espece.domain.EncaissementEspeces;
import tn.tp.dev.espece.domain.EncaissementFactory;
import tn.tp.dev.espece.domain.EncaissementRepository;
import tn.tp.dev.espece.domain.SystemeVerificationCaisse;

import java.util.UUID;

@Service
public class EncaissementService {

    private final EncaissementRepository repository;
    private final SystemeVerificationCaisse caisse;
    private final EncaissementFactory factory = new EncaissementFactory();

    public EncaissementService(EncaissementRepository repository, SystemeVerificationCaisse caisse) {
        this.repository = repository;
        this.caisse = caisse;
    }

    /** Une tentative déjà traitée n'est pas encaissée à nouveau : son premier résultat est renvoyé. */
    public EncaissementEspeces encaisser(DemandeEncaissement demande) {
        return repository.findByTentativeId(demande.tentativeId()).orElseGet(() -> traiter(demande));
    }

    private EncaissementEspeces traiter(DemandeEncaissement demande) {
        var resultat = caisse.verifier(demande.montantDu(), demande.montantRemis());
        try {
            return repository.save(factory.creer(demande, resultat));
        } catch (DataIntegrityViolationException e) {
            // La même tentative vient d'être enregistrée par une requête simultanée.
            return repository.findByTentativeId(demande.tentativeId()).orElseThrow(() -> e);
        }
    }

    public EncaissementEspeces consulter(UUID id) {
        return repository.findById(id).orElseThrow(() -> new EncaissementIntrouvableException(id));
    }
}
