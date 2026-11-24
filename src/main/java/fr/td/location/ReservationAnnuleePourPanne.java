package fr.td.location;

import java.time.Instant;
import java.util.Objects;

/** Fait métier utilisable pour prévenir l'usager ; aucun appel à NotiFlash. */
public record ReservationAnnuleePourPanne(ReservationId reservationId, UsagerId usagerId,
                                        VeloId veloId, Instant instant) {
    public ReservationAnnuleePourPanne {
        Objects.requireNonNull(reservationId, "La réservation est obligatoire.");
        Objects.requireNonNull(usagerId, "L'usager est obligatoire.");
        Objects.requireNonNull(veloId, "Le vélo est obligatoire.");
        Objects.requireNonNull(instant, "La date est obligatoire.");
    }
}
