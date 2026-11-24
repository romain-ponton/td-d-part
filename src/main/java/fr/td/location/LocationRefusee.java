package fr.td.location;

/** Refus d'une commande de location par un invariant du vélo. */
public final class LocationRefusee extends IllegalStateException {
    public LocationRefusee(String raison) {
        super(raison);
    }
}
