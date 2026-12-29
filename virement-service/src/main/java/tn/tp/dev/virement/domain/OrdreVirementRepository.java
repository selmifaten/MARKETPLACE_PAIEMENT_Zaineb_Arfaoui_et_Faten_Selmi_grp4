package tn.tp.dev.virement.domain;

import java.util.Optional;

public interface OrdreVirementRepository {

    OrdreVirement save(OrdreVirement ordre);

    Optional<OrdreVirement> findByTentativeId(String tentativeId);
}
