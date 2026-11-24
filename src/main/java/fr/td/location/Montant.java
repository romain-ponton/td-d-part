package fr.td.location;

/** Montant non négatif en centimes d'euro, sans calcul en virgule flottante. */
public record Montant(long centimes) {
    public Montant {
        if (centimes < 0) {
            throw new IllegalArgumentException("Un montant ne peut pas être négatif.");
        }
    }
}
