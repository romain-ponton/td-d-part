package fr.td.location;

/** Identité stable d'une réservation, distincte de la future location. */
public record ReservationId(String valeur) {
    public ReservationId {
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalArgumentException("L'identifiant de réservation est obligatoire.");
        }
        valeur = valeur.strip();
    }
}
