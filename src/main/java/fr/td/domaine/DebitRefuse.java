package fr.td.domaine;

import java.util.Objects;

/** Événement métier : le débit de la course indiquée a été refusé. */
public record DebitRefuse(UsagerId usagerId, LocationId locationId, Montant montant) {
    public DebitRefuse {
        Objects.requireNonNull(usagerId, "L'usager est obligatoire.");
        Objects.requireNonNull(locationId, "La course est obligatoire.");
        Objects.requireNonNull(montant, "Le montant refusé est obligatoire.");
    }
}
