package fr.td.facturation;

import fr.td.location.LocationId;
import fr.td.location.Montant;
import fr.td.location.UsagerId;
import java.util.Objects;

/** Événement : PaySûr a refusé le débit de la course (V17). */
public record DebitRefuse(UsagerId usagerId, LocationId locationId, Montant montant) {
    public DebitRefuse {
        Objects.requireNonNull(usagerId, "L'usager est obligatoire.");
        Objects.requireNonNull(locationId, "La course est obligatoire.");
        Objects.requireNonNull(montant, "Le montant refusé est obligatoire.");
    }
}
