package fr.td.location;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Agrégat principal du core : racine Usager.
 * Invariants : V2 (caution valide au départ), V3 (au plus une location en cours),
 * V10 (une gratuité station pleine par location), V16 (crédit de fermeture distinct),
 * V17 (aucun départ si le compte est bloqué). Chaque commande acceptée renvoie son événement ;
 * une commande refusée lève LocationRefusee sans rien modifier.
 */
public final class Usager {
    public static final int MINUTES_STATION_PLEINE = 15;
    public static final int MINUTES_FERMETURE = 15;
    private final UsagerId id;
    private final Formule formule;
    private Caution caution;
    private Location locationEnCours;
    private boolean bloquePourImpaye;

    public Usager(UsagerId id, Formule formule, Caution caution) {
        this.id = Objects.requireNonNull(id, "L'usager est obligatoire.");
        this.formule = Objects.requireNonNull(formule, "La formule est obligatoire.");
        this.caution = Objects.requireNonNull(caution, "La caution est obligatoire.");
    }

    /** V2, V3, V17 ici ; V3 (vélo libre), V4, V5, V11 vérifiés par le Vélo passé en paramètre. */
    public LocationCommencee louer(LocationId locationId, Velo velo, Instant debut,
                                   boolean deverrouillageConfirme) {
        Objects.requireNonNull(locationId, "La location est obligatoire.");
        Objects.requireNonNull(velo, "Le vélo est obligatoire.");
        Objects.requireNonNull(debut, "Le début est obligatoire.");
        if (bloquePourImpaye) { throw new LocationRefusee("V17 : le compte est bloqué pour impayé."); }
        if (locationEnCours != null) { throw new LocationRefusee("V3 : au plus un vélo loué par usager."); }
        if (!caution.estValideA(debut)) { throw new LocationRefusee("V2 : une caution valide est nécessaire."); }
        Location nouvelle = new Location(locationId, velo.id(), id, formule, debut);
        velo.demarrerLocation(locationId, debut, deverrouillageConfirme);
        locationEnCours = nouvelle;
        return new LocationCommencee(id, locationId, velo.id(), formule, debut);
    }

    /** V8 : seule une télémétrie de verrouillage à une borne termine la location. */
    public LocationTerminee restituer(Velo velo, Telemetrie confirmation) {
        verifierVelo(velo);
        Objects.requireNonNull(confirmation, "La confirmation est obligatoire.");
        // H4 : ne pas recontrôler la caution pour terminer une location existante.
        Location terminee = locationEnCours.terminer(confirmation.horodatage(), false);
        velo.confirmerRestitution(locationEnCours.id(), confirmation);
        locationEnCours = null;
        return terminee.commeEvenement();
    }

    /** V12 : la panne termine la location sur place et met le vélo hors service. */
    public LocationTerminee signalerPanne(Velo velo, Instant maintenant) {
        verifierVelo(velo);
        Location terminee = locationEnCours.terminer(maintenant, true);
        velo.terminerPourPanne(locationEnCours.id());
        locationEnCours = null;
        return terminee.commeEvenement();
    }

    /** V10 : une seule gratuité de 15 minutes par location, pour une station réellement pleine. */
    public GratuiteStationPleineAccordee signalerStationPleine(StationId station, boolean aucuneBorneLibre) {
        Objects.requireNonNull(station, "La station est obligatoire.");
        verifierLocation();
        locationEnCours = locationEnCours.accorderStationPleine(aucuneBorneLibre);
        return new GratuiteStationPleineAccordee(id, locationEnCours.id(), station, MINUTES_STATION_PLEINE);
    }

    /** V16 et H7 : 15 minutes par station fermée, une seule fois pour une même station. */
    public Optional<CreditDeFermetureAccorde> prevenirFermeture(StationId station) {
        verifierLocation();
        Location avant = locationEnCours;
        locationEnCours = locationEnCours.accorderFermeture(station);
        if (locationEnCours == avant) { return Optional.empty(); }
        return Optional.of(new CreditDeFermetureAccorde(id, locationEnCours.id(), station, MINUTES_FERMETURE));
    }

    /** V2 et H4 : la nouvelle caution vaut pour les prochains départs, pas pour la location en cours. */
    public CautionActualisee actualiserCaution(Caution caution) {
        this.caution = Objects.requireNonNull(caution, "La caution est obligatoire.");
        return new CautionActualisee(id, caution);
    }

    /** V17 : commande envoyée par la policy BlocageApresDebitRefuse. */
    public CompteBloque bloquerPourImpaye(LocationId course) {
        Objects.requireNonNull(course, "La course impayée est obligatoire.");
        bloquePourImpaye = true;
        return new CompteBloque(id, course);
    }

    /** V17 : seul un règlement confirmé débloque le compte. */
    public ImpayesRegularises regulariserImpayes(boolean paiementConfirme) {
        if (!paiementConfirme) { throw new LocationRefusee("V17 : le règlement doit être confirmé."); }
        bloquePourImpaye = false;
        return new ImpayesRegularises(id);
    }

    private void verifierLocation() {
        if (locationEnCours == null) { throw new LocationRefusee("L'usager n'a pas de location en cours."); }
    }

    private void verifierVelo(Velo velo) {
        Objects.requireNonNull(velo, "Le vélo est obligatoire.");
        verifierLocation();
        if (!locationEnCours.veloId().equals(velo.id())) {
            throw new LocationRefusee("Ce vélo n'est pas celui de la location de l'usager.");
        }
    }

    public UsagerId id() { return id; }
    public Formule formule() { return formule; }
    public Caution caution() { return caution; }
    public boolean estBloquePourImpaye() { return bloquePourImpaye; }
    /** Droits de départ V2/V3/V17 ; le vélo décide séparément de sa disponibilité. */
    public boolean peutLouerA(Instant instant) {
        Objects.requireNonNull(instant, "La date est obligatoire.");
        return !bloquePourImpaye && locationEnCours == null && caution.estValideA(instant);
    }
    public Optional<Location> locationEnCours() { return Optional.ofNullable(locationEnCours); }

    @Override
    public boolean equals(Object autre) {
        return this == autre || autre instanceof Usager usager && id.equals(usager.id);
    }

    @Override
    public int hashCode() { return id.hashCode(); }
}
