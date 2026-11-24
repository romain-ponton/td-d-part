package fr.td.location;

import java.time.Instant;
import java.util.Objects;

/** Événement : l'usager a déverrouillé un vélo louable à une borne (V2, V3, V4, V5). */
public record LocationCommencee(UsagerId usagerId, LocationId locationId, VeloId veloId,
                                Formule formule, Instant debut) {
    public LocationCommencee {
        Objects.requireNonNull(usagerId, "L'usager est obligatoire.");
        Objects.requireNonNull(locationId, "La location est obligatoire.");
        Objects.requireNonNull(veloId, "Le vélo est obligatoire.");
        Objects.requireNonNull(formule, "La formule est obligatoire.");
        Objects.requireNonNull(debut, "Le début est obligatoire.");
    }
}
