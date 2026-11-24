package fr.td.location;

import java.time.Instant;
import java.util.Objects;

/**
 * Événement : la location est terminée, par verrouillage confirmé (V8) ou par panne (V12).
 * Il porte tout ce dont la facturation a besoin pour calculer la course (V9, V10, V16).
 */
public record LocationTerminee(UsagerId usagerId, LocationId locationId, VeloId veloId,
                               Formule formule, Instant debut, Instant fin,
                               int minutesOffertes, boolean pourPanne) {
    public LocationTerminee {
        Objects.requireNonNull(usagerId, "L'usager est obligatoire.");
        Objects.requireNonNull(locationId, "La location est obligatoire.");
        Objects.requireNonNull(veloId, "Le vélo est obligatoire.");
        Objects.requireNonNull(formule, "La formule est obligatoire.");
        Objects.requireNonNull(debut, "Le début est obligatoire.");
        Objects.requireNonNull(fin, "La fin est obligatoire.");
        if (fin.isBefore(debut)) { throw new IllegalArgumentException("La fin précède le début."); }
        if (minutesOffertes < 0) { throw new IllegalArgumentException("Les minutes offertes sont positives."); }
    }
}
