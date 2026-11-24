package fr.td.location;

/** Niveau de batterie, exprimé en pourcentage entier. */
public record PourcentageBatterie(int valeur) {
    public PourcentageBatterie {
        if (valeur < 0 || valeur > 100) {
            throw new IllegalArgumentException("La batterie doit être comprise entre 0 et 100 %.");
        }
    }
}
