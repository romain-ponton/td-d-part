package fr.td.location;

/** Référence à une station, distincte d'une position géographique. */
public record StationId(String valeur) {
    public StationId {
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalArgumentException("L'identifiant de la station est obligatoire.");
        }
        valeur = valeur.strip();
    }
}
