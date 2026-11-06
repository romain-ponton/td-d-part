package fr.td.domaine;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/** Racine de l'agrégat qui protège le quota V3 et les conditions du compte V2/V17. */
public final class Usager {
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

    public Location louer(LocationId locationId, Velo velo, Instant debut,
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
        return nouvelle;
    }

    public Location restituer(Velo velo, Telemetrie confirmation) {
        verifierVelo(velo);
        Objects.requireNonNull(confirmation, "La confirmation est obligatoire.");
        // H4 : ne pas recontrôler la caution pour terminer une location existante.
        Location terminee = locationEnCours.terminer(confirmation.horodatage(), false);
        velo.confirmerRestitution(locationEnCours.id(), confirmation);
        locationEnCours = null;
        return terminee;
    }

    public Location signalerPanne(Velo velo, Instant maintenant) {
        verifierVelo(velo);
        Location terminee = locationEnCours.terminer(maintenant, true);
        velo.terminerPourPanne(locationEnCours.id());
        locationEnCours = null;
        return terminee;
    }

    public void signalerStationPleine(StationId station, boolean aucuneBorneLibre) {
        Objects.requireNonNull(station, "La station est obligatoire.");
        verifierLocation();
        locationEnCours = locationEnCours.accorderStationPleine(aucuneBorneLibre);
    }

    public void prevenirFermeture(StationId station) {
        verifierLocation();
        locationEnCours = locationEnCours.accorderFermeture(station);
    }

    public void actualiserCaution(Caution caution) {
        this.caution = Objects.requireNonNull(caution, "La caution est obligatoire.");
    }

    public void enregistrerResultatDebit(boolean accepte) {
        if (!accepte) { bloquePourImpaye = true; }
    }

    public void regulariserImpayes(boolean paiementConfirme) {
        if (!paiementConfirme) { throw new LocationRefusee("V17 : le règlement doit être confirmé."); }
        bloquePourImpaye = false;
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
