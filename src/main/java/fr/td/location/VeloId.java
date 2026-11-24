package fr.td.location;

/** Identifiant stable d'un vélo de la flotte. */
public record VeloId(String valeur) {
    public VeloId {
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalArgumentException("L'identifiant du vélo est obligatoire.");
        }
        valeur = valeur.strip();
    }
}
