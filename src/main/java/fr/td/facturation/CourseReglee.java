package fr.td.facturation;

import fr.td.location.LocationId;
import fr.td.location.Montant;
import fr.td.location.UsagerId;
import java.util.Objects;

/** Événement : le débit de la course a été accepté, directement ou après régularisation. */
public record CourseReglee(UsagerId usagerId, LocationId locationId, Montant montant) {
    public CourseReglee {
        Objects.requireNonNull(usagerId, "L'usager est obligatoire.");
        Objects.requireNonNull(locationId, "La course est obligatoire.");
        Objects.requireNonNull(montant, "Le montant est obligatoire.");
    }
}
