package fr.td.location;

import java.time.Instant;
import java.util.Objects;

/** Événement : la batterie amovible a été échangée ; son niveau est inconnu jusqu'au relevé suivant (H3). */
public record BatterieChangee(VeloId veloId, BatterieId ancienne, BatterieId nouvelle, Instant instant) {
    public BatterieChangee {
        Objects.requireNonNull(veloId, "Le vélo est obligatoire.");
        Objects.requireNonNull(ancienne, "L'ancienne batterie est obligatoire.");
        Objects.requireNonNull(nouvelle, "La nouvelle batterie est obligatoire.");
        Objects.requireNonNull(instant, "La date est obligatoire.");
    }
}
