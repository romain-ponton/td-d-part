package fr.td.location;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Agrégat du cycle de réservation : délai de dix minutes (V6) et annulation H1.
 * L'exclusivité du vélo et la sanction complète V7 restent à intégrer.
 */
public final class Reservation {
    public static final Duration DUREE = Duration.ofMinutes(10);
    private final ReservationId id;
    private final UsagerId usagerId;
    private final VeloId veloId;
    private final Instant debut;
    private final Instant expiration;
    private EtatReservation etat = EtatReservation.EN_COURS;

    public Reservation(ReservationId id, UsagerId usagerId, VeloId veloId, Instant debut) {
        this.id = Objects.requireNonNull(id, "La réservation est obligatoire.");
        this.usagerId = Objects.requireNonNull(usagerId, "L'usager est obligatoire.");
        this.veloId = Objects.requireNonNull(veloId, "Le vélo est obligatoire.");
        this.debut = Objects.requireNonNull(debut, "Le début est obligatoire.");
        this.expiration = debut.plus(DUREE);
    }

    /** À l'échéance exacte, seule une réservation encore en cours expire. */
    public Optional<ReservationExpiree> constaterExpiration(Instant maintenant) {
        Objects.requireNonNull(maintenant, "La date est obligatoire.");
        if (maintenant.isBefore(debut)) {
            throw new IllegalArgumentException("La date ne peut pas précéder la réservation.");
        }
        if (etat != EtatReservation.EN_COURS || maintenant.isBefore(expiration)) { return Optional.empty(); }
        etat = EtatReservation.EXPIREE;
        return Optional.of(new ReservationExpiree(id, usagerId, expiration));
    }

    Optional<ReservationAnnuleePourPanne> annulerPourPanne(Instant maintenant) {
        constaterExpiration(maintenant);
        if (etat != EtatReservation.EN_COURS) { return Optional.empty(); }
        ReservationAnnuleePourPanne annulation =
                new ReservationAnnuleePourPanne(id, usagerId, veloId, maintenant);
        etat = EtatReservation.ANNULEE_POUR_PANNE;
        return Optional.of(annulation);
    }

    /** Seules les expirations ordinaires sont candidates au décompte V7. */
    public boolean compteCommeExpiration() { return etat == EtatReservation.EXPIREE; }

    public ReservationId id() { return id; }
    public UsagerId usagerId() { return usagerId; }
    public VeloId veloId() { return veloId; }
    public Instant debut() { return debut; }
    public Instant expiration() { return expiration; }
    public EtatReservation etat() { return etat; }

    @Override
    public boolean equals(Object autre) {
        return this == autre || autre instanceof Reservation reservation && id.equals(reservation.id);
    }

    @Override
    public int hashCode() { return id.hashCode(); }
}
