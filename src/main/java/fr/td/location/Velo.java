package fr.td.location;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Disponibilité physique ; l'Usager porte la limite d'une location de V3. */
public final class Velo {
    public static final int BATTERIE_MINIMALE_LOCATION = 20;
    public static final Duration FRAICHEUR_MAXIMALE = Duration.ofMinutes(5);
    private final VeloId id;
    private BatterieId batterieId;
    private Telemetrie telemetrie;
    private LocationId locationEnCours;
    private boolean horsService;
    private Instant batterieChangeeA;
    private final Map<UsagerId, Instant> signalements = new HashMap<>();

    public Velo(VeloId id, BatterieId batterieId, Telemetrie telemetrie) {
        this.id = Objects.requireNonNull(id, "Le numéro de cadre est obligatoire.");
        this.batterieId = Objects.requireNonNull(batterieId, "Le numéro de batterie est obligatoire.");
        this.telemetrie = Objects.requireNonNull(telemetrie, "Le relevé initial est obligatoire.");
        verifierProvenance(telemetrie);
        horsService = telemetrie.anomalieDetectee();
    }

    public boolean estLouable(Instant maintenant) {
        Objects.requireNonNull(maintenant, "La date est obligatoire.");
        return !horsService && locationEnCours == null
                && (batterieChangeeA == null || telemetrie.horodatage().isAfter(batterieChangeeA))
                && telemetrie.borneConfirmee().isPresent() && telemetrie.cadenasVerrouille()
                && telemetrie.batterie().valeur() >= BATTERIE_MINIMALE_LOCATION
                && !telemetrie.horodatage().isAfter(maintenant)
                && !telemetrie.horodatage().isBefore(maintenant.minus(FRAICHEUR_MAXIMALE));
    }

    /** Accessible par les commandes de l'Usager, pour empêcher de contourner V3. */
    void demarrerLocation(LocationId locationId, Instant debut, boolean deverrouillageConfirme) {
        Objects.requireNonNull(locationId, "L'identifiant de location est obligatoire.");
        if (!estLouable(debut)) {
            throw new LocationRefusee("V3/V4/V5/V11 : vélo occupé, hors service, hors borne ou relevé insuffisant.");
        }
        if (!deverrouillageConfirme) {
            throw new LocationRefusee("V3 : la location commence au déverrouillage confirmé par l'application.");
        }
        locationEnCours = locationId;
    }

    /** V8 : seule une confirmation de verrouillage à une borne libère le vélo. */
    void confirmerRestitution(LocationId locationId, Telemetrie confirmation) {
        verifierLocation(locationId);
        Objects.requireNonNull(confirmation, "La confirmation est obligatoire.");
        verifierProvenance(confirmation);
        if (!confirmation.cadenasVerrouille() || confirmation.borneConfirmee().isEmpty()) {
            throw new LocationRefusee("V8 : le verrouillage à une borne doit être confirmé par télémétrie.");
        }
        if (confirmation.horodatage().isBefore(telemetrie.horodatage())
                || confirmation.horodatage().equals(telemetrie.horodatage()) && !confirmation.equals(telemetrie)) {
            throw new LocationRefusee("H6 : un ancien relevé ne peut pas confirmer la restitution.");
        }
        actualiserTelemetrie(confirmation);
        locationEnCours = null;
    }

    /** V12 : exception à V8, la panne termine la location sur place. */
    void terminerPourPanne(LocationId locationId) {
        verifierLocation(locationId);
        locationEnCours = null;
        horsService = true;
    }

    /** V4, V5, V11 et H6 : renvoie la mise hors service si le relevé remonte une anomalie. */
    public Optional<VeloMisHorsService> actualiserTelemetrie(Telemetrie releve) {
        Objects.requireNonNull(releve, "Le relevé est obligatoire.");
        verifierProvenance(releve);
        // H6 : ignorer les doublons et les messages arrivés dans le désordre.
        if (!releve.horodatage().isAfter(telemetrie.horodatage())) { return Optional.empty(); }
        telemetrie = releve;
        if (!releve.anomalieDetectee() || horsService) { return Optional.empty(); }
        horsService = true;
        return Optional.of(new VeloMisHorsService(id, releve.horodatage(), VeloMisHorsService.Motif.ANOMALIE_VOLTRAK));
    }

    /** V11 : deux usagers distincts dans une fenêtre glissante de 24 heures ; renvoie la mise hors service. */
    public Optional<VeloMisHorsService> signaler(UsagerId usagerId, Instant maintenant) {
        Objects.requireNonNull(usagerId, "L'usager est obligatoire.");
        Objects.requireNonNull(maintenant, "La date est obligatoire.");
        if (signalements.values().stream().anyMatch(date -> date.isAfter(maintenant))) {
            throw new IllegalArgumentException("Les signalements doivent être enregistrés chronologiquement.");
        }
        Instant limite = maintenant.minus(Duration.ofHours(24));
        signalements.values().removeIf(date -> date.isBefore(limite));
        signalements.put(usagerId, maintenant);
        if (signalements.size() < 2 || horsService) { return Optional.empty(); }
        horsService = true;
        return Optional.of(new VeloMisHorsService(id, maintenant, VeloMisHorsService.Motif.DEUX_SIGNALEMENTS));
    }

    /** V13 : une réponse positive du contrôle atelier est indispensable. */
    public VeloRemisEnCirculation controlerAAtelier(TechnicienId technicien, boolean controleConcluant) {
        Objects.requireNonNull(technicien, "Le technicien est obligatoire.");
        if (!horsService || locationEnCours != null || !controleConcluant) {
            throw new LocationRefusee("V13 : contrôle concluant à l'atelier sur un vélo hors service non loué requis.");
        }
        horsService = false;
        signalements.clear();
        return new VeloRemisEnCirculation(id, technicien);
    }

    /** H3 : après échange, attendre un relevé postérieur au changement sur chaque vélo. */
    public BatterieChangee changerBatterie(BatterieId nouvelleBatterie, Instant instant) {
        Objects.requireNonNull(nouvelleBatterie, "La batterie est obligatoire.");
        Objects.requireNonNull(instant, "La date de changement est obligatoire.");
        if (!horsService || locationEnCours != null || batterieId.equals(nouvelleBatterie)
                || instant.isBefore(telemetrie.horodatage())
                || batterieChangeeA != null && instant.isBefore(batterieChangeeA)) {
            throw new LocationRefusee("H3 : changement de batterie à l'atelier, sans location, à une date cohérente.");
        }
        BatterieChangee evenement = new BatterieChangee(id, batterieId, nouvelleBatterie, instant);
        batterieId = nouvelleBatterie;
        batterieChangeeA = instant;
        return evenement;
    }

    /** Commande de la supervision : retirer un vélo de la location (V11). */
    public VeloMisHorsService mettreHorsService(Instant instant) {
        Objects.requireNonNull(instant, "La date est obligatoire.");
        horsService = true;
        return new VeloMisHorsService(id, instant, VeloMisHorsService.Motif.SUPERVISION);
    }

    private void verifierProvenance(Telemetrie releve) {
        if (!id.equals(releve.veloId())) {
            throw new IllegalArgumentException("Le relevé appartient à un autre numéro de cadre.");
        }
    }

    private void verifierLocation(LocationId locationId) {
        Objects.requireNonNull(locationId, "La location est obligatoire.");
        if (!locationId.equals(locationEnCours)) {
            throw new LocationRefusee("La location n'est pas celle de ce vélo.");
        }
    }

    public VeloId id() { return id; }
    public BatterieId batterieId() { return batterieId; }
    public Telemetrie telemetrie() { return telemetrie; }
    public Optional<LocationId> locationEnCours() { return Optional.ofNullable(locationEnCours); }
    public EtatVelo etat() {
        if (horsService) { return EtatVelo.HORS_SERVICE; }
        return locationEnCours == null ? EtatVelo.DISPONIBLE : EtatVelo.EN_LOCATION;
    }

    @Override
    public boolean equals(Object autre) {
        return this == autre || autre instanceof Velo velo && id.equals(velo.id);
    }

    @Override
    public int hashCode() { return id.hashCode(); }
}
