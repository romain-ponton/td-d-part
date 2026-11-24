package fr.td.location;

/** Identité du technicien qui confirme le contrôle à l'atelier. */
public record TechnicienId(String valeur) {
    public TechnicienId {
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalArgumentException("L'identifiant du technicien est obligatoire.");
        }
        valeur = valeur.strip();
    }
}
