package tn.tp.dev.espece.domain;

import java.util.Optional;
import java.util.UUID;

public interface EncaissementRepository {

    EncaissementEspeces save(EncaissementEspeces encaissement);

    Optional<EncaissementEspeces> findById(UUID id);

    Optional<EncaissementEspeces> findByTentativeId(String tentativeId);
}
