package tn.tp.dev.paiement.application;

import org.springframework.stereotype.Component;
import tn.tp.dev.paiement.domain.ProcesseurPaiement;
import tn.tp.dev.paiement.domain.TypePaiement;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Choisit le processeur selon le type. Ajouter un type ne demande aucun changement ici. */
@Component
public class ProcesseurPaiementFactory {

    private final Map<TypePaiement, ProcesseurPaiement> processeurs;

    public ProcesseurPaiementFactory(List<ProcesseurPaiement> processeurs) {
        this.processeurs = processeurs.stream()
                .collect(Collectors.toMap(ProcesseurPaiement::type, Function.identity()));
    }

    public ProcesseurPaiement pour(TypePaiement type) {
        ProcesseurPaiement processeur = processeurs.get(type);
        if (processeur == null) {
            throw new IllegalStateException("Aucun processeur pour le type " + type);
        }
        return processeur;
    }
}
