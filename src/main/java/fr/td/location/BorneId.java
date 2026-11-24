package fr.td.location;

/** Une borne accueille et verrouille un vélo. */
public record BorneId(String valeur) {
    public BorneId {
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalArgumentException("L'identifiant de la borne est obligatoire.");
        }
        valeur = valeur.strip();
    }
}
