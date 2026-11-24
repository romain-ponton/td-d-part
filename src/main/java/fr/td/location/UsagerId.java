package fr.td.location;

/** Identité de l'usager, terme retenu par la métropole. */
public record UsagerId(String valeur) {
    public UsagerId {
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalArgumentException("L'identifiant de l'usager est obligatoire.");
        }
        valeur = valeur.strip();
    }
}
