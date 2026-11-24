package fr.td.location;

import java.time.Instant;
import java.util.Objects;

/** V2 : réponse PaySûr traduite en pré-autorisation de 150 euros. */
public record Caution(Montant montant, Instant expiration, boolean autorisee) {
    public Caution {
        Objects.requireNonNull(montant, "Le montant de caution est obligatoire.");
        Objects.requireNonNull(expiration, "L'expiration de caution est obligatoire.");
        if (montant.centimes() != 15_000) {
            throw new IllegalArgumentException("V2 : la caution est de 150 euros.");
        }
    }

    public boolean estValideA(Instant instant) {
        Objects.requireNonNull(instant, "La date de contrôle est obligatoire.");
        return autorisee && instant.isBefore(expiration);
    }
}
