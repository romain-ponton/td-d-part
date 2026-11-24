package fr.td.location;

/** Une annulation pour panne est distincte d'une expiration imputable à l'usager. */
public enum EtatReservation {
    EN_COURS,
    EXPIREE,
    ANNULEE_POUR_PANNE
}
