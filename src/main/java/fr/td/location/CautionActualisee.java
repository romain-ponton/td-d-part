package fr.td.location;

import java.util.Objects;

/** Événement : la caution de l'usager a été renouvelée ou refusée (V2, H4). */
public record CautionActualisee(UsagerId usagerId, Caution caution) {
    public CautionActualisee {
        Objects.requireNonNull(usagerId, "L'usager est obligatoire.");
        Objects.requireNonNull(caution, "La caution est obligatoire.");
    }
}
