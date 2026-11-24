package fr.td.location;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/** Valeurs Voltrak déjà traduites ; borne null signifie hors borne. */
public record Telemetrie(VeloId veloId, Instant horodatage, PourcentageBatterie batterie,
                        Position position, boolean cadenasVerrouille,
                        BorneId borne, boolean anomalieDetectee) {
    public Telemetrie {
        Objects.requireNonNull(veloId, "Le numéro de cadre est obligatoire.");
        Objects.requireNonNull(horodatage, "L'horodatage du relevé est obligatoire.");
        Objects.requireNonNull(batterie, "La batterie est obligatoire.");
        Objects.requireNonNull(position, "La position est obligatoire.");
    }

    public Optional<BorneId> borneConfirmee() { return Optional.ofNullable(borne); }
}
