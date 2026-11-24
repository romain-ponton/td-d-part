package fr.td.location;

import java.util.Objects;

/** Événement : un technicien a contrôlé le vélo à l'atelier (V13). */
public record VeloRemisEnCirculation(VeloId veloId, TechnicienId technicien) {
    public VeloRemisEnCirculation {
        Objects.requireNonNull(veloId, "Le vélo est obligatoire.");
        Objects.requireNonNull(technicien, "Le technicien est obligatoire.");
    }
}
