package fr.td.location;

import java.time.Instant;
import java.util.Objects;

/** Événement : le vélo ne peut plus être loué avant un contrôle atelier (V11, V12, V13). */
public record VeloMisHorsService(VeloId veloId, Instant instant, Motif motif) {
    /** Ce qui a provoqué la mise hors service. */
    public enum Motif { ANOMALIE_VOLTRAK, DEUX_SIGNALEMENTS, PANNE_EN_TRAJET, SUPERVISION }

    public VeloMisHorsService {
        Objects.requireNonNull(veloId, "Le vélo est obligatoire.");
        Objects.requireNonNull(instant, "La date est obligatoire.");
        Objects.requireNonNull(motif, "Le motif est obligatoire.");
    }
}
