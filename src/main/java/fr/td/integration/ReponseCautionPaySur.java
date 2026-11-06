package fr.td.integration;

import java.time.Instant;
import java.util.Objects;

/** Réponse externe simulée ; ses codes restent hors du package domaine. */
public record ReponseCautionPaySur(String code, long montantCentimes, Instant expiration) {
    public ReponseCautionPaySur {
        Objects.requireNonNull(code, "Le code PaySûr est obligatoire.");
        Objects.requireNonNull(expiration, "L'expiration est obligatoire.");
    }
}
