package fr.td.domaine;

import java.util.Objects;

/** V17 : quand un débit est refusé, alors demander à l'usager de bloquer son compte. */
public final class BlocageApresDebitRefuse {
    public void quand(DebitRefuse evenement, Usager usager) {
        Objects.requireNonNull(evenement, "L'événement est obligatoire.");
        Objects.requireNonNull(usager, "L'usager est obligatoire.");
        if (!evenement.usagerId().equals(usager.id())) {
            throw new IllegalArgumentException("Le débit refusé concerne un autre usager.");
        }
        usager.enregistrerResultatDebit(false);
    }
}
