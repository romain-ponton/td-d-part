package fr.td.location;

/** Coordonnées géographiques en degrés. */
public record Position(double latitude, double longitude) {
    public Position {
        if (!Double.isFinite(latitude) || latitude < -90 || latitude > 90) {
            throw new IllegalArgumentException("La latitude doit être comprise entre -90 et 90 degrés.");
        }
        if (!Double.isFinite(longitude) || longitude < -180 || longitude > 180) {
            throw new IllegalArgumentException("La longitude doit être comprise entre -180 et 180 degrés.");
        }
    }
}
