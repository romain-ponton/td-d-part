package fr.td.location;

import java.util.Objects;

/** Événement : le compte ne peut plus louer après le débit refusé d'une course (V17). */
public record CompteBloque(UsagerId usagerId, LocationId course) {
    public CompteBloque {
        Objects.requireNonNull(usagerId, "L'usager est obligatoire.");
        Objects.requireNonNull(course, "La course impayée est obligatoire.");
    }
}
