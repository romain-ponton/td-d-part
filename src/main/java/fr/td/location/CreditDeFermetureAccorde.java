package fr.td.location;

import java.util.Objects;

/** Événement : 15 minutes offertes après la fermeture d'une station, distinctes de V10 (V16). */
public record CreditDeFermetureAccorde(UsagerId usagerId, LocationId locationId,
                                       StationId station, int minutes) {
    public CreditDeFermetureAccorde {
        Objects.requireNonNull(usagerId, "L'usager est obligatoire.");
        Objects.requireNonNull(locationId, "La location est obligatoire.");
        Objects.requireNonNull(station, "La station est obligatoire.");
    }
}
