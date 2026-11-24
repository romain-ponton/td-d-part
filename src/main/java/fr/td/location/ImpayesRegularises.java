package fr.td.location;

import java.util.Objects;

/** Événement : le règlement est confirmé, le compte peut de nouveau louer (V17). */
public record ImpayesRegularises(UsagerId usagerId) {
    public ImpayesRegularises {
        Objects.requireNonNull(usagerId, "L'usager est obligatoire.");
    }
}
