package fr.td.domaine;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/** H1 : annuler la réservation du vélo hors service, sans report ni expiration. */
public final class AnnulationReservationApresPanne {
    public Optional<ReservationAnnuleePourPanne> quand(Velo velo, Reservation reservation,
                                                     Instant maintenant) {
        Objects.requireNonNull(velo, "Le vélo est obligatoire.");
        Objects.requireNonNull(reservation, "La réservation est obligatoire.");
        Objects.requireNonNull(maintenant, "La date est obligatoire.");
        if (!velo.id().equals(reservation.veloId())) {
            throw new IllegalArgumentException("La réservation concerne un autre vélo.");
        }
        if (velo.etat() != EtatVelo.HORS_SERVICE) { return Optional.empty(); }
        return reservation.annulerPourPanne(maintenant);
    }
}
