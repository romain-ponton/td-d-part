package fr.td.domaine;

import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/** Entité immuable de l'agrégat Usager ; ses évolutions conservent LocationId. */
public final class Location {
    private final LocationId id;
    private final VeloId veloId;
    private final UsagerId usagerId;
    private final Formule formule;
    private final Instant debut;
    private final Instant fin;
    private final boolean panne;
    private final boolean stationPleineUtilisee;
    private final Set<StationId> stationsFermees;

    Location(LocationId id, VeloId veloId, UsagerId usagerId, Formule formule, Instant debut) {
        this(id, veloId, usagerId, formule, debut, null, false, false, Set.of());
    }

    private Location(LocationId id, VeloId veloId, UsagerId usagerId, Formule formule,
                     Instant debut, Instant fin, boolean panne,
                     boolean stationPleineUtilisee, Set<StationId> stationsFermees) {
        this.id = Objects.requireNonNull(id);
        this.veloId = Objects.requireNonNull(veloId);
        this.usagerId = Objects.requireNonNull(usagerId);
        this.formule = Objects.requireNonNull(formule);
        this.debut = Objects.requireNonNull(debut);
        this.fin = fin;
        this.panne = panne;
        this.stationPleineUtilisee = stationPleineUtilisee;
        this.stationsFermees = Set.copyOf(stationsFermees);
    }

    Location terminer(Instant fin, boolean panne) {
        Objects.requireNonNull(fin, "La date de fin est obligatoire.");
        if (this.fin != null || fin.isBefore(debut)) {
            throw new LocationRefusee("Une location doit finir à partir de son début, une seule fois.");
        }
        return new Location(id, veloId, usagerId, formule, debut, fin, panne,
                stationPleineUtilisee, stationsFermees);
    }

    Location accorderStationPleine(boolean aucuneBorneLibre) {
        if (fin != null || !aucuneBorneLibre || stationPleineUtilisee) {
            throw new LocationRefusee("V10 : une seule gratuité pour une station réellement pleine.");
        }
        return new Location(id, veloId, usagerId, formule, debut, null, false, true, stationsFermees);
    }

    Location accorderFermeture(StationId stationId) {
        Objects.requireNonNull(stationId, "La station est obligatoire.");
        if (fin != null) { throw new LocationRefusee("V16 : la location doit être en cours."); }
        if (stationsFermees.contains(stationId)) { return this; }
        Set<StationId> fermees = new HashSet<>(stationsFermees);
        fermees.add(stationId);
        return new Location(id, veloId, usagerId, formule, debut, null, false, stationPleineUtilisee, fermees);
    }

    /** V9/V10/V12/V16 et H2/H5/H8 : calcul sans appel au paiement. */
    public Montant montant(Tarif tarif) {
        Objects.requireNonNull(tarif, "Le tarif est obligatoire.");
        if (fin == null) { throw new LocationRefusee("Une location en cours ne peut pas être facturée."); }
        Duration duree = Duration.between(debut, fin);
        long minutes = duree.toMinutes();
        if (duree.compareTo(Duration.ofMinutes(minutes)) > 0) { minutes++; }
        long gratuites = minutesSupplementaires();
        if (formule.estAbonnement()) { gratuites += tarif.minutesGratuitesAbonne(); }
        long payantes = Math.max(0, minutes - gratuites);
        long fixe = formule.estAbonnement() || panne ? 0 : tarif.deverrouillage().centimes();
        return new Montant(Math.addExact(fixe, Math.multiplyExact(payantes, tarif.minute().centimes())));
    }

    public int minutesSupplementaires() {
        return Math.multiplyExact(15, Math.addExact(stationPleineUtilisee ? 1 : 0, stationsFermees.size()));
    }

    public LocationId id() { return id; }
    public VeloId veloId() { return veloId; }
    public UsagerId usagerId() { return usagerId; }
    public Formule formule() { return formule; }
    public Instant debut() { return debut; }
    public Optional<Instant> fin() { return Optional.ofNullable(fin); }
    public boolean termineePourPanne() { return panne; }
    public boolean stationPleineUtilisee() { return stationPleineUtilisee; }

    @Override
    public boolean equals(Object autre) {
        return this == autre || autre instanceof Location location && id.equals(location.id);
    }

    @Override
    public int hashCode() { return id.hashCode(); }
}
