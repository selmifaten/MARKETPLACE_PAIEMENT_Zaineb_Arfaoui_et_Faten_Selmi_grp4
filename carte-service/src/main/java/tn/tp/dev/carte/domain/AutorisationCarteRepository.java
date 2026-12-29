package tn.tp.dev.carte.domain;

import java.util.Optional;

public interface AutorisationCarteRepository {

    AutorisationCarte save(AutorisationCarte autorisation);

    Optional<AutorisationCarte> findByTentativeId(String tentativeId);
}
