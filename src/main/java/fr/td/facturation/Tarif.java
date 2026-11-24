package fr.td.facturation;

import fr.td.location.Montant;
import java.util.Objects;

/** Paramètres métier modifiables sans réécrire le calcul de la course (V9). */
public record Tarif(Montant deverrouillage, Montant minute, int minutesGratuitesAbonne) {
    public Tarif {
        Objects.requireNonNull(deverrouillage, "Le prix de déverrouillage est obligatoire.");
        Objects.requireNonNull(minute, "Le prix de la minute est obligatoire.");
        if (minutesGratuitesAbonne < 0) {
            throw new IllegalArgumentException("La durée gratuite doit être positive ou nulle.");
        }
    }

    public static Tarif enVigueur() {
        return new Tarif(new Montant(100), new Montant(15), 30);
    }
}
