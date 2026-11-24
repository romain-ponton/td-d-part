package fr.td.location;

import java.util.Objects;

/** Événement : 15 minutes offertes pour une station pleine, une seule fois par location (V10). */
public record GratuiteStationPleineAccordee(UsagerId usagerId, LocationId locationId,
                                            StationId station, int minutes) {
    public GratuiteStationPleineAccordee {
        Objects.requireNonNull(usagerId, "L'usager est obligatoire.");
        Objects.requireNonNull(locationId, "La location est obligatoire.");
        Objects.requireNonNull(station, "La station est obligatoire.");
    }
}
