package fr.td.location;

/** V1 : les deux abonnements s'appliquent sans restriction de station. */
public enum Formule {
    A_LA_COURSE,
    ABONNEMENT_MENSUEL,
    ABONNEMENT_ANNUEL;

    public boolean estAbonnement() { return this != A_LA_COURSE; }
}
