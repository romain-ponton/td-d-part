package fr.td.location;

import java.util.Objects;
import java.util.Optional;

/**
 * Policy H1 : quand le vélo réservé est mis hors service, alors annuler la réservation,
 * sans report sur un autre vélo et sans la compter comme expirée pour V7.
 * La policy ne décide rien : c'est la Réservation qui accepte ou non l'annulation.
 */
public final class AnnulationReservationApresPanne {
    public Optional<ReservationAnnuleePourPanne> quand(VeloMisHorsService evenement, Reservation reservation) {
        Objects.requireNonNull(evenement, "L'événement est obligatoire.");
        Objects.requireNonNull(reservation, "La réservation est obligatoire.");
        if (!evenement.veloId().equals(reservation.veloId())) {
            throw new IllegalArgumentException("La réservation concerne un autre vélo.");
        }
        return reservation.annulerPourPanne(evenement.instant());
    }
}
