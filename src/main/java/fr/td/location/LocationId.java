package fr.td.location;

/** Identifiant stable d'une location. */
public record LocationId(String valeur) {
    public LocationId {
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalArgumentException("L'identifiant de la location est obligatoire.");
        }
        valeur = valeur.strip();
    }
}
