package fr.td.location;

/** Numéro de la batterie amovible, indépendant du numéro de cadre. */
public record BatterieId(String valeur) {
    public BatterieId {
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalArgumentException("Le numéro de batterie est obligatoire.");
        }
        valeur = valeur.strip();
    }
}
