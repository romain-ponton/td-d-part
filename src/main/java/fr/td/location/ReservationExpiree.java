package fr.td.location;

import java.time.Instant;
import java.util.Objects;

/** Événement : la réservation n'a pas été suivie d'un déverrouillage en 10 minutes (V6, compte pour V7). */
public record ReservationExpiree(ReservationId reservationId, UsagerId usagerId, Instant instant) {
    public ReservationExpiree {
        Objects.requireNonNull(reservationId, "La réservation est obligatoire.");
        Objects.requireNonNull(usagerId, "L'usager est obligatoire.");
        Objects.requireNonNull(instant, "La date est obligatoire.");
    }
}
