package fr.td;

import fr.td.facturation.*;
import fr.td.location.*;
import fr.td.integration.ReponseCautionPaySur;
import fr.td.integration.TraductionCautionPaySur;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import static fr.td.Verificateur.*;

/** Vérifications du dossier client : règles V et hypothèses justifiées H. */
public class Verifications {
    private static final Instant DEBUT = Instant.parse("2026-11-06T07:15:00Z");
    private static final Position GARE = new Position(47.3833, 0.6939);
    private static final Position HALLES = new Position(47.3910, 0.6780);
    private static final BorneId BORNE_GARE = new BorneId("GARE-01");
    private static final BorneId BORNE_HALLES = new BorneId("HALLES-01");
    private static final LocationId LOCATION = new LocationId("L-001");
    private static final Tarif TARIF = Tarif.enVigueur();
    private static final CalculDuPrixDeLaCourse PRIX = new CalculDuPrixDeLaCourse();
    private static int echecs;

    public static void main(String[] args) {
        valeursEtIdentites();
        conditionsDeLocation();
        restitution();
        tarification();
        maintenance();
        hypotheses();
        integrationEtCoordination();
        facturationEtExploitation();
        scenarios();
        bilan();
        if (echecs != 0) {
            throw new AssertionError(echecs + " vérification(s) en échec ou à faire.");
        }
    }

    private static void valeursEtIdentites() {
        titre("Valeurs et identités métier");
        verifier("VO1", "les identifiants refusent les valeurs absentes et blanches", () -> {
            for (String valeur : new String[] {null, "", " \t "}) {
                refuseAvec(IllegalArgumentException.class, () -> new UsagerId(valeur));
                refuseAvec(IllegalArgumentException.class, () -> new VeloId(valeur));
                refuseAvec(IllegalArgumentException.class, () -> new LocationId(valeur));
                refuseAvec(IllegalArgumentException.class, () -> new ReservationId(valeur));
                refuseAvec(IllegalArgumentException.class, () -> new BatterieId(valeur));
                refuseAvec(IllegalArgumentException.class, () -> new BorneId(valeur));
                refuseAvec(IllegalArgumentException.class, () -> new StationId(valeur));
                refuseAvec(IllegalArgumentException.class, () -> new TechnicienId(valeur));
            }
            attendu(new UsagerId("U1"), new UsagerId(" U1 "));
        });
        verifier("VO2", "batterie et coordonnées refusent les valeurs impossibles", () -> {
            attendu(0, new PourcentageBatterie(0).valeur());
            attendu(100, new PourcentageBatterie(100).valeur());
            refuseAvec(IllegalArgumentException.class, () -> new PourcentageBatterie(-1));
            refuseAvec(IllegalArgumentException.class, () -> new PourcentageBatterie(101));
            new Position(90, 180);
            new Position(-90, -180);
            for (double latitude : new double[] {-91, 91, Double.NaN, Double.POSITIVE_INFINITY}) {
                refuseAvec(IllegalArgumentException.class, () -> new Position(latitude, 0));
            }
            for (double longitude : new double[] {-181, 181, Double.NaN, Double.NEGATIVE_INFINITY}) {
                refuseAvec(IllegalArgumentException.class, () -> new Position(0, longitude));
            }
        });
        verifier("VO3", "montant, caution et tarif valident leurs invariants", () -> {
            refuseAvec(IllegalArgumentException.class, () -> new Montant(-1));
            refuseAvec(IllegalArgumentException.class,
                    () -> new Caution(new Montant(14999), DEBUT, true));
            refuseAvec(IllegalArgumentException.class,
                    () -> new Tarif(new Montant(0), new Montant(15), -1));
            refuseAvec(NullPointerException.class,
                    () -> new Telemetrie(new VeloId("V1"), null, new PourcentageBatterie(80), GARE, true, BORNE_GARE, false));
        });
        verifier("ID1", "l'identité du vélo reste son cadre malgré l'état et la batterie", () -> {
            Velo premier = velo("V1", 80);
            Velo meme = velo("V1", 20);
            Set<Velo> ensemble = new HashSet<>();
            ensemble.add(premier);
            premier.mettreHorsService(DEBUT);
            premier.changerBatterie(new BatterieId("BAT-NEUVE"), DEBUT);
            attendu(premier, meme);
            attendu(premier.hashCode(), meme.hashCode());
            attendu(true, ensemble.contains(meme));
            differents(premier, velo("V2", 80));
        });
        verifier("ID2", "l'identité de l'usager ne dépend pas de sa caution ni de son blocage", () -> {
            Usager premier = usager("U1", Formule.A_LA_COURSE);
            Usager meme = usager("U1", Formule.ABONNEMENT_ANNUEL);
            premier.bloquerPourImpaye(LOCATION);
            attendu(premier, meme);
            attendu(premier.hashCode(), meme.hashCode());
            differents(premier, usager("U2", Formule.A_LA_COURSE));
        });
        verifier("ID3", "les vues immuables de location gardent leur identité", () -> {
            Usager usager = usager("U1", Formule.A_LA_COURSE);
            Velo velo = velo("V1", 80);
            usager.louer(LOCATION, velo, DEBUT, true);
            Location initiale = usager.locationEnCours().orElseThrow();
            usager.signalerStationPleine(new StationId("HALL"), true);
            Location avecGratuite = usager.locationEnCours().orElseThrow();
            attendu(initiale, avecGratuite);
            attendu(initiale.hashCode(), avecGratuite.hashCode());
            attendu(true, avecGratuite.fin().isEmpty());
            attendu(0, initiale.minutesSupplementaires());
            attendu(15, avecGratuite.minutesSupplementaires());
        });
    }

    private static void conditionsDeLocation() {
        titre("V1 à V5 : conditions de départ");
        verifier("V1", "les trois formules distinguent la course et les deux abonnements", () -> {
            attendu(3, Formule.values().length);
            attendu(false, Formule.A_LA_COURSE.estAbonnement());
            attendu(true, Formule.ABONNEMENT_MENSUEL.estAbonnement());
            attendu(true, Formule.ABONNEMENT_ANNUEL.estAbonnement());
        });
        verifier("V2", "une caution absente d'autorisation ou expirée interdit la location", () -> {
            Velo velo = velo("V1", 80);
            for (Caution caution : new Caution[] {
                    new Caution(new Montant(15000), DEBUT.plusSeconds(60), false),
                    new Caution(new Montant(15000), DEBUT, true)}) {
                Usager usager = new Usager(new UsagerId("U1"), Formule.A_LA_COURSE, caution);
                refuseAvec(LocationRefusee.class, () -> usager.louer(LOCATION, velo, DEBUT, true));
                attendu(true, usager.locationEnCours().isEmpty());
                attendu(true, velo.locationEnCours().isEmpty());
            }
        });
        verifier("V2", "une caution valide permet le départ et produit LocationCommencee", () -> {
            Usager usager = usager("U1", Formule.A_LA_COURSE);
            Velo velo = velo("V1", 80);
            attendu(new LocationCommencee(usager.id(), LOCATION, velo.id(), Formule.A_LA_COURSE, DEBUT),
                    usager.louer(LOCATION, velo, DEBUT, true));
            attendu(LOCATION, velo.locationEnCours().orElseThrow());
        });
        verifier("V3", "un usager ne peut pas louer deux vélos même s'ils sont disponibles", () -> {
            Usager usager = usager("U1", Formule.A_LA_COURSE);
            Velo premier = velo("V1", 80);
            Velo second = velo("V2", 80);
            usager.louer(LOCATION, premier, DEBUT, true);
            refuseAvec(LocationRefusee.class,
                    () -> usager.louer(new LocationId("L2"), second, DEBUT, true));
            attendu(premier.id(), usager.locationEnCours().orElseThrow().veloId());
            attendu(true, second.locationEnCours().isEmpty());
            attendu(true, second.estLouable(DEBUT));
        });
        verifier("V3", "un même vélo ne peut pas être loué par deux usagers", () -> {
            Velo velo = velo("V1", 80);
            usager("U1", Formule.A_LA_COURSE).louer(LOCATION, velo, DEBUT, true);
            Usager autre = usager("U2", Formule.A_LA_COURSE);
            refuseAvec(LocationRefusee.class, () -> autre.louer(new LocationId("L2"), velo, DEBUT, true));
            attendu(true, autre.locationEnCours().isEmpty());
            attendu(LOCATION, velo.locationEnCours().orElseThrow());
        });
        verifier("V3", "le départ exige une borne et un déverrouillage confirmé", () -> {
            Usager usager = usager("U1", Formule.A_LA_COURSE);
            Velo velo = velo("V1", 80);
            refuseAvec(LocationRefusee.class, () -> usager.louer(LOCATION, velo, DEBUT, false));
            attendu(true, velo.locationEnCours().isEmpty());
            Velo horsBorne = new Velo(new VeloId("V2"), new BatterieId("BAT2"),
                    releve("V2", DEBUT, 80, true, null, false));
            refuseAvec(LocationRefusee.class, () -> usager.louer(LOCATION, horsBorne, DEBUT, true));
            attendu(true, usager.locationEnCours().isEmpty());
        });
        verifier("V4", "à 19 %, le départ est refusé et rien ne change", () -> {
            Velo velo = velo("V1", 19);
            Usager usager = usager("U1", Formule.A_LA_COURSE);
            refuseAvec(LocationRefusee.class, () -> usager.louer(LOCATION, velo, DEBUT, true));
            attendu(true, usager.locationEnCours().isEmpty());
            attendu(true, velo.locationEnCours().isEmpty());
        });
        verifier("V4", "à 20 % selon le dernier relevé reçu, le départ produit LocationCommencee", () -> {
            Velo velo = velo("V1", 19);
            Usager usager = usager("U1", Formule.A_LA_COURSE);
            Instant nouveauReleve = DEBUT.plusSeconds(1);
            velo.actualiserTelemetrie(releve("V1", nouveauReleve, 20, true, BORNE_GARE, false));
            attendu(new LocationCommencee(usager.id(), LOCATION, velo.id(), Formule.A_LA_COURSE, nouveauReleve),
                    usager.louer(LOCATION, velo, nouveauReleve, true));
        });
        verifier("V5", "un relevé de cinq minutes exactement permet le départ", () -> {
            Velo velo = velo("V1", 80);
            Usager usager = usager("U1", Formule.A_LA_COURSE);
            Instant depart = DEBUT.plusSeconds(300);
            attendu(new LocationCommencee(usager.id(), LOCATION, velo.id(), Formule.A_LA_COURSE, depart),
                    usager.louer(LOCATION, velo, depart, true));
        });
        verifier("V5", "au-delà de cinq minutes sans relevé, le départ est refusé et rien ne change", () -> {
            Velo velo = velo("V1", 80);
            attendu(false, velo.estLouable(DEBUT.plusSeconds(300).plusNanos(1)));
            Usager usager = usager("U1", Formule.A_LA_COURSE);
            refuseAvec(LocationRefusee.class,
                    () -> usager.louer(LOCATION, velo, DEBUT.plusSeconds(301), true));
            attendu(true, usager.locationEnCours().isEmpty());
            attendu(true, velo.locationEnCours().isEmpty());
        });
    }

    private static void restitution() {
        titre("V8 : restitution confirmée par le boîtier");
        verifier("V8", "sans cadenas verrouillé et borne, la location reste ouverte", () -> {
            Usager usager = usager("U1", Formule.A_LA_COURSE);
            Velo velo = velo("V1", 80);
            usager.louer(LOCATION, velo, DEBUT, true);
            refuseAvec(LocationRefusee.class, () -> usager.restituer(velo,
                    releve("V1", DEBUT.plusSeconds(60), 70, false, BORNE_HALLES, false)));
            refuseAvec(LocationRefusee.class, () -> usager.restituer(velo,
                    releve("V1", DEBUT.plusSeconds(60), 70, true, null, false)));
            attendu(LOCATION, usager.locationEnCours().orElseThrow().id());
            attendu(LOCATION, velo.locationEnCours().orElseThrow());
            attendu(GARE, velo.telemetrie().position());
        });
        verifier("V8", "la confirmation produit LocationTerminee et libère les deux agrégats", () -> {
            Usager usager = usager("U1", Formule.A_LA_COURSE);
            Velo velo = velo("V1", 80);
            usager.louer(LOCATION, velo, DEBUT, true);
            Instant fin = DEBUT.plusSeconds(840);
            attendu(new LocationTerminee(usager.id(), LOCATION, velo.id(), Formule.A_LA_COURSE, DEBUT, fin, 0, false),
                    usager.restituer(velo, retour(velo, fin)));
            attendu(HALLES, velo.telemetrie().position());
            attendu(true, usager.locationEnCours().isEmpty());
            attendu(true, velo.locationEnCours().isEmpty());
            attendu(true, velo.estLouable(fin));
            refuseAvec(LocationRefusee.class, () -> usager.restituer(velo, retour(velo, fin)));
        });
        verifier("V8", "une confirmation d'un autre vélo ou antérieure au départ est refusée", () -> {
            Usager usager = usager("U1", Formule.A_LA_COURSE);
            Velo velo = velo("V1", 80);
            usager.louer(LOCATION, velo, DEBUT, true);
            refuseAvec(IllegalArgumentException.class, () -> usager.restituer(velo,
                    releve("V2", DEBUT.plusSeconds(60), 70, true, BORNE_HALLES, false)));
            refuseAvec(LocationRefusee.class, () -> usager.restituer(velo, retour(velo, DEBUT.minusSeconds(1))));
            refuseAvec(LocationRefusee.class, () -> usager.restituer(velo("V2", 80), retour(velo, DEBUT.plusSeconds(60))));
            attendu(LOCATION, usager.locationEnCours().orElseThrow().id());
            attendu(LOCATION, velo.locationEnCours().orElseThrow());
        });
    }

    private static void tarification() {
        titre("V9, V10, V16 : prix et gratuités");
        verifier("V9", "à la course, 14 minutes coûtent 3,10 euros", () -> {
            attendu(new Montant(310), PRIX.montant(locationTerminee(Formule.A_LA_COURSE, 14), TARIF));
        });
        verifier("V9", "les deux abonnements incluent le déverrouillage et 30 minutes", () -> {
            for (Formule formule : new Formule[] {Formule.ABONNEMENT_MENSUEL, Formule.ABONNEMENT_ANNUEL}) {
                attendu(new Montant(0), PRIX.montant(locationTerminee(formule, 30), TARIF));
                attendu(new Montant(30), PRIX.montant(locationTerminee(formule, 32), TARIF));
            }
        });
        verifier("V9", "le calcul accepte un nouveau tarif sans changer le modèle", () -> {
            Tarif nouveau = new Tarif(new Montant(200), new Montant(25), 45);
            attendu(new Montant(550), PRIX.montant(locationTerminee(Formule.A_LA_COURSE, 14), nouveau));
        });
        verifier("V10", "une station pleine signalée produit GratuiteStationPleineAccordee", () -> {
            Usager usager = usager("U1", Formule.A_LA_COURSE);
            Velo velo = velo("V1", 80);
            usager.louer(LOCATION, velo, DEBUT, true);
            attendu(new GratuiteStationPleineAccordee(usager.id(), LOCATION, new StationId("S1"), 15),
                    usager.signalerStationPleine(new StationId("S1"), true));
            LocationTerminee terminee = usager.restituer(velo, retour(velo, DEBUT.plusSeconds(20 * 60)));
            attendu(new Montant(175), PRIX.montant(terminee, TARIF));
        });
        verifier("V10", "sans station pleine, ou une seconde fois, la gratuité est refusée", () -> {
            Usager usager = usager("U1", Formule.A_LA_COURSE);
            usager.louer(LOCATION, velo("V1", 80), DEBUT, true);
            refuseAvec(LocationRefusee.class, () -> usager.signalerStationPleine(new StationId("S1"), false));
            attendu(0, usager.locationEnCours().orElseThrow().minutesSupplementaires());
            usager.signalerStationPleine(new StationId("S1"), true);
            refuseAvec(LocationRefusee.class, () -> usager.signalerStationPleine(new StationId("S2"), true));
            attendu(15, usager.locationEnCours().orElseThrow().minutesSupplementaires());
        });
        verifier("V16", "la fermeture ajoute 15 minutes même après une station pleine", () -> {
            Usager usager = usager("U1", Formule.A_LA_COURSE);
            Velo velo = velo("V1", 80);
            usager.louer(LOCATION, velo, DEBUT, true);
            usager.signalerStationPleine(new StationId("S1"), true);
            attendu(new CreditDeFermetureAccorde(usager.id(), LOCATION, new StationId("S2"), 15),
                    usager.prevenirFermeture(new StationId("S2")).orElseThrow());
            attendu(30, usager.locationEnCours().orElseThrow().minutesSupplementaires());
        });
        verifier("V16", "une fermeture ne consomme pas le droit à la gratuité station pleine", () -> {
            Usager usager = usager("U1", Formule.A_LA_COURSE);
            usager.louer(LOCATION, velo("V1", 80), DEBUT, true);
            usager.prevenirFermeture(new StationId("S1"));
            attendu(false, usager.locationEnCours().orElseThrow().stationPleineUtilisee());
            usager.signalerStationPleine(new StationId("S2"), true);
            attendu(30, usager.locationEnCours().orElseThrow().minutesSupplementaires());
        });
    }

    private static void maintenance() {
        titre("V11 à V13 : signalements et atelier");
        verifier("V11", "une anomalie Voltrak met immédiatement le vélo hors service", () -> {
            Velo velo = velo("V1", 80);
            attendu(new VeloMisHorsService(velo.id(), DEBUT.plusSeconds(1), VeloMisHorsService.Motif.ANOMALIE_VOLTRAK),
                    velo.actualiserTelemetrie(releve("V1", DEBUT.plusSeconds(1), 80, true, BORNE_GARE, true)).orElseThrow());
            attendu(EtatVelo.HORS_SERVICE, velo.etat());
            refuseAvec(LocationRefusee.class,
                    () -> usager("U1", Formule.A_LA_COURSE).louer(LOCATION, velo, DEBUT.plusSeconds(1), true));
        });
        verifier("V11", "deux signalements du même usager ne valent pas deux usagers", () -> {
            Velo velo = velo("V1", 80);
            velo.signaler(new UsagerId("U1"), DEBUT);
            attendu(true, velo.signaler(new UsagerId("U1"), DEBUT.plusSeconds(60)).isEmpty());
            attendu(EtatVelo.DISPONIBLE, velo.etat());
            attendu(VeloMisHorsService.Motif.DEUX_SIGNALEMENTS,
                    velo.signaler(new UsagerId("U2"), DEBUT.plusSeconds(120)).orElseThrow().motif());
            attendu(EtatVelo.HORS_SERVICE, velo.etat());
        });
        verifier("V11", "les signalements plus anciens que 24 heures sortent du compte", () -> {
            Velo velo = velo("V1", 80);
            velo.signaler(new UsagerId("U1"), DEBUT);
            velo.signaler(new UsagerId("U2"), DEBUT.plus(Duration.ofHours(24)).plusSeconds(1));
            attendu(EtatVelo.DISPONIBLE, velo.etat());
        });
        verifier("V12", "une panne termine sur place sans confirmation à une borne", () -> {
            Usager usager = usager("U1", Formule.A_LA_COURSE);
            Velo velo = velo("V1", 80);
            usager.louer(LOCATION, velo, DEBUT, true);
            velo.actualiserTelemetrie(releve("V1", DEBUT.plusSeconds(120), 75, false, null, false));
            LocationTerminee terminee = usager.signalerPanne(velo, DEBUT.plusSeconds(14 * 60));
            attendu(true, terminee.pourPanne());
            attendu(new Montant(210), PRIX.montant(terminee, TARIF));
            attendu(EtatVelo.HORS_SERVICE, velo.etat());
            attendu(true, usager.locationEnCours().isEmpty());
            attendu(true, velo.locationEnCours().isEmpty());
        });
        verifier("V13", "seul un contrôle atelier concluant permet la remise en circulation", () -> {
            Velo velo = velo("V1", 80);
            velo.mettreHorsService(DEBUT);
            refuseAvec(LocationRefusee.class, () -> velo.controlerAAtelier(new TechnicienId("T1"), false));
            refuseAvec(NullPointerException.class, () -> velo.controlerAAtelier(null, true));
            attendu(EtatVelo.HORS_SERVICE, velo.etat());
            attendu(new VeloRemisEnCirculation(velo.id(), new TechnicienId("T1")),
                    velo.controlerAAtelier(new TechnicienId("T1"), true));
            attendu(true, velo.estLouable(DEBUT));
        });
        verifier("V13", "un contrôle ne peut pas libérer un vélo encore en location", () -> {
            Velo velo = velo("V1", 80);
            Usager usager = usager("U1", Formule.A_LA_COURSE);
            usager.louer(LOCATION, velo, DEBUT, true);
            velo.mettreHorsService(DEBUT);
            refuseAvec(LocationRefusee.class, () -> velo.controlerAAtelier(new TechnicienId("T1"), true));
            attendu(LOCATION, velo.locationEnCours().orElseThrow());
        });
        verifier("V17", "un compte bloqué pour impayé ne peut pas louer sans règlement confirmé", () -> {
            Usager usager = usager("U1", Formule.A_LA_COURSE);
            Velo velo = velo("V1", 80);
            attendu(new CompteBloque(usager.id(), LOCATION), usager.bloquerPourImpaye(LOCATION));
            refuseAvec(LocationRefusee.class, () -> usager.louer(new LocationId("L2"), velo, DEBUT, true));
            refuseAvec(LocationRefusee.class, () -> usager.regulariserImpayes(false));
            attendu(true, usager.estBloquePourImpaye());
            attendu(true, velo.locationEnCours().isEmpty());
        });
        verifier("V17", "après un règlement confirmé, ImpayesRegularises et le départ est accepté", () -> {
            Usager usager = usager("U1", Formule.A_LA_COURSE);
            Velo velo = velo("V1", 80);
            usager.bloquerPourImpaye(LOCATION);
            attendu(new ImpayesRegularises(usager.id()), usager.regulariserImpayes(true));
            attendu(new LocationCommencee(usager.id(), new LocationId("L2"), velo.id(), Formule.A_LA_COURSE, DEBUT),
                    usager.louer(new LocationId("L2"), velo, DEBUT, true));
        });
    }

    private static void hypotheses() {
        titre("Hypothèses justifiées, section 9");
        verifier("V6", "une réservation non suivie d'un déverrouillage expire à dix minutes et produit ReservationExpiree", () -> {
            Reservation reservation = new Reservation(new ReservationId("R1"), new UsagerId("U1"), new VeloId("V1"), DEBUT);
            attendu(new ReservationExpiree(new ReservationId("R1"), new UsagerId("U1"), DEBUT.plusSeconds(600)),
                    reservation.constaterExpiration(DEBUT.plusSeconds(600)).orElseThrow());
            attendu(true, reservation.compteCommeExpiration());
        });
        verifier("V6", "avant dix minutes, la réservation n'expire pas", () -> {
            Reservation reservation = new Reservation(new ReservationId("R1"), new UsagerId("U1"), new VeloId("V1"), DEBUT);
            attendu(true, reservation.constaterExpiration(DEBUT.plusSeconds(599)).isEmpty());
            attendu(EtatReservation.EN_COURS, reservation.etat());
            refuseAvec(IllegalArgumentException.class, () -> reservation.constaterExpiration(DEBUT.minusSeconds(1)));
        });
        verifier("H1", "une anomalie annule la réservation sans report ni expiration pénalisante", () -> {
            Velo velo = velo("V1", 80);
            Velo autreVelo = velo("V2", 80);
            UsagerId usager = new UsagerId("Emma");
            Reservation reservation = new Reservation(new ReservationId("R1"), usager, velo.id(), DEBUT);
            Instant panne = DEBUT.plusSeconds(120);
            VeloMisHorsService horsService = velo.actualiserTelemetrie(
                    releve("V1", panne, 80, true, BORNE_GARE, true)).orElseThrow();
            AnnulationReservationApresPanne policy = new AnnulationReservationApresPanne();
            attendu(new ReservationAnnuleePourPanne(new ReservationId("R1"), usager, velo.id(), panne),
                    policy.quand(horsService, reservation).orElseThrow());
            attendu(EtatReservation.ANNULEE_POUR_PANNE, reservation.etat());
            attendu(velo.id(), reservation.veloId());
            attendu(true, autreVelo.estLouable(panne));
            attendu(true, policy.quand(horsService, reservation).isEmpty());
            reservation.constaterExpiration(DEBUT.plusSeconds(660));
            attendu(false, reservation.compteCommeExpiration());
            Reservation temoin = new Reservation(new ReservationId("R2"), usager, autreVelo.id(), DEBUT);
            temoin.constaterExpiration(DEBUT.plusSeconds(660));
            attendu(true, temoin.compteCommeExpiration());
            attendu(1L, List.of(reservation, temoin).stream().filter(Reservation::compteCommeExpiration).count());
        });
        verifier("H1", "un seul signalement ne produit rien et la panne d'un autre vélo ne peut pas annuler", () -> {
            Velo velo = velo("V1", 80);
            Reservation reservation = new Reservation(new ReservationId("R1"), new UsagerId("U1"), velo.id(), DEBUT);
            attendu(true, velo.signaler(new UsagerId("U2"), DEBUT.plusSeconds(60)).isEmpty());
            VeloMisHorsService autre = velo("V2", 80).mettreHorsService(DEBUT.plusSeconds(120));
            refuseAvec(IllegalArgumentException.class,
                    () -> new AnnulationReservationApresPanne().quand(autre, reservation));
            attendu(EtatReservation.EN_COURS, reservation.etat());
        });
        verifier("H1", "une panne survenue après l'expiration ne transforme pas le non-retrait en annulation", () -> {
            Velo velo = velo("V1", 80);
            Reservation reservation = new Reservation(new ReservationId("R1"), new UsagerId("U1"), velo.id(), DEBUT);
            attendu(DEBUT.plusSeconds(600), reservation.expiration());
            reservation.constaterExpiration(DEBUT.plusSeconds(600));
            VeloMisHorsService horsService = velo.mettreHorsService(DEBUT.plusSeconds(660));
            attendu(true, new AnnulationReservationApresPanne().quand(horsService, reservation).isEmpty());
            attendu(EtatReservation.EXPIREE, reservation.etat());
            attendu(true, reservation.compteCommeExpiration());
        });
        verifier("H1", "deux usagers qui signalent le vélo entraînent aussi l'annulation sans pénalité", () -> {
            Velo velo = velo("V1", 80);
            Reservation reservation = new Reservation(new ReservationId("R1"), new UsagerId("Emma"), velo.id(), DEBUT);
            velo.signaler(new UsagerId("U1"), DEBUT.plusSeconds(60));
            VeloMisHorsService horsService = velo.signaler(new UsagerId("U2"), DEBUT.plusSeconds(120)).orElseThrow();
            attendu(true, new AnnulationReservationApresPanne().quand(horsService, reservation).isPresent());
            attendu(EtatReservation.ANNULEE_POUR_PANNE, reservation.etat());
            attendu(false, reservation.compteCommeExpiration());
        });
        verifier("H2", "une panne non retrouvée ne rétablit pas le déverrouillage facturé", () -> {
            Usager usager = usager("U1", Formule.A_LA_COURSE);
            Velo velo = velo("V1", 80);
            usager.louer(LOCATION, velo, DEBUT, true);
            LocationTerminee terminee = usager.signalerPanne(velo, DEBUT.plusSeconds(60));
            velo.controlerAAtelier(new TechnicienId("T1"), true);
            attendu(new Montant(15), PRIX.montant(terminee, TARIF));
        });
        verifier("H3", "un échange de batteries invalide les deux anciens niveaux jusqu'aux nouveaux relevés", () -> {
            Velo premier = velo("V1", 80);
            Velo second = velo("V2", 10);
            BatterieId batteriePremier = premier.batterieId();
            BatterieId batterieSecond = second.batterieId();
            premier.mettreHorsService(DEBUT);
            second.mettreHorsService(DEBUT);
            Instant changement = DEBUT.plusSeconds(1);
            attendu(new BatterieChangee(premier.id(), batteriePremier, batterieSecond, changement),
                    premier.changerBatterie(batterieSecond, changement));
            second.changerBatterie(batteriePremier, changement);
            premier.controlerAAtelier(new TechnicienId("T1"), true);
            second.controlerAAtelier(new TechnicienId("T1"), true);
            attendu(false, premier.estLouable(changement));
            attendu(false, second.estLouable(changement));
            second.actualiserTelemetrie(releve("V2", changement, 80, true, BORNE_GARE, false));
            attendu(false, second.estLouable(changement));
            Instant nouveauReleve = changement.plusSeconds(1);
            premier.actualiserTelemetrie(releve("V1", nouveauReleve, 10, true, BORNE_GARE, false));
            second.actualiserTelemetrie(releve("V2", nouveauReleve, 80, true, BORNE_GARE, false));
            attendu(false, premier.estLouable(nouveauReleve));
            attendu(true, second.estLouable(nouveauReleve));
        });
        verifier("H4", "une caution expirée en trajet n'empêche pas la restitution mais interdit le départ suivant", () -> {
            Usager malik = usager("Malik", Formule.A_LA_COURSE);
            Velo velo = velo("V1", 80);
            malik.louer(LOCATION, velo, DEBUT, true);
            malik.actualiserCaution(new Caution(new Montant(15000), DEBUT.plusSeconds(60), false));
            Instant fin = DEBUT.plusSeconds(600);
            malik.restituer(velo, retour(velo, fin));
            refuseAvec(LocationRefusee.class, () -> malik.louer(new LocationId("L2"), velo, fin, true));
            attendu(true, velo.locationEnCours().isEmpty());
        });
        verifier("H5", "les 30 minutes abonné et les 15 minutes station pleine s'additionnent", () -> {
            Usager emma = usager("Emma", Formule.ABONNEMENT_MENSUEL);
            Velo velo = velo("V1", 80);
            emma.louer(LOCATION, velo, DEBUT, true);
            emma.signalerStationPleine(new StationId("HOTEL"), true);
            LocationTerminee terminee = emma.restituer(velo, retour(velo, DEBUT.plusSeconds(32 * 60)));
            attendu(new Montant(0), PRIX.montant(terminee, TARIF));
        });
        verifier("H6", "les relevés anciens et dupliqués ne remplacent pas le dernier état", () -> {
            Velo velo = velo("V1", 80);
            Telemetrie recent = releve("V1", DEBUT.plusSeconds(60), 15, true, BORNE_GARE, false);
            velo.actualiserTelemetrie(recent);
            velo.actualiserTelemetrie(releve("V1", DEBUT.plusSeconds(30), 100, true, BORNE_GARE, false));
            velo.actualiserTelemetrie(releve("V1", DEBUT.plusSeconds(60), 100, true, BORNE_GARE, false));
            attendu(recent, velo.telemetrie());
            attendu(false, velo.estLouable(DEBUT.plusSeconds(60)));
            attendu(false, velo.estLouable(DEBUT));
        });
        verifier("H6", "un relevé de restitution antérieur au dernier relevé ne libère pas le vélo", () -> {
            Usager usager = usager("U1", Formule.A_LA_COURSE);
            Velo velo = velo("V1", 80);
            usager.louer(LOCATION, velo, DEBUT, true);
            velo.actualiserTelemetrie(releve("V1", DEBUT.plusSeconds(120), 70, false, null, false));
            refuseAvec(LocationRefusee.class, () -> usager.restituer(velo, retour(velo, DEBUT.plusSeconds(60))));
            attendu(LOCATION, usager.locationEnCours().orElseThrow().id());
            attendu(LOCATION, velo.locationEnCours().orElseThrow());
        });
        verifier("H7", "24 heures exactement restent dans la fenêtre de signalements", () -> {
            Velo velo = velo("V1", 80);
            velo.signaler(new UsagerId("U1"), DEBUT);
            velo.signaler(new UsagerId("U2"), DEBUT.plus(Duration.ofHours(24)));
            attendu(EtatVelo.HORS_SERVICE, velo.etat());
        });
        verifier("H7", "une même fermeture reçue deux fois ne double pas le crédit", () -> {
            Usager usager = usager("U1", Formule.A_LA_COURSE);
            usager.louer(LOCATION, velo("V1", 80), DEBUT, true);
            attendu(true, usager.prevenirFermeture(new StationId("S1")).isPresent());
            attendu(true, usager.prevenirFermeture(new StationId("S1")).isEmpty());
            attendu(15, usager.locationEnCours().orElseThrow().minutesSupplementaires());
        });
        verifier("H8", "une minute commencée est facturée, sans déverrouillage en cas de panne", () -> {
            Usager usager = usager("U1", Formule.A_LA_COURSE);
            Velo velo = velo("V1", 80);
            usager.louer(LOCATION, velo, DEBUT, true);
            attendu(new Montant(130), PRIX.montant(usager.restituer(velo, retour(velo, DEBUT.plusSeconds(61))), TARIF));
            Usager autre = usager("U2", Formule.A_LA_COURSE);
            Velo autreVelo = velo("V2", 80);
            autre.louer(new LocationId("L2"), autreVelo, DEBUT, true);
            attendu(new Montant(0), PRIX.montant(autre.signalerPanne(autreVelo, DEBUT), TARIF));
        });
    }

    private static void integrationEtCoordination() {
        titre("ACL, domain service et policy");
        verifier("ACL1", "AUTHORIZED devient une caution métier valide de 150 euros", () -> {
            Caution caution = new TraductionCautionPaySur().traduire(
                    new ReponseCautionPaySur("AUTHORIZED", 15000, DEBUT.plusSeconds(3600)));
            attendu(new Montant(15000), caution.montant());
            attendu(true, caution.estValideA(DEBUT));
        });
        verifier("ACL2", "EXPIRED_CARD devient une caution refusée qui empêche le départ", () -> {
            Caution caution = new TraductionCautionPaySur().traduire(
                    new ReponseCautionPaySur("EXPIRED_CARD", 15000, DEBUT.plusSeconds(3600)));
            Usager usager = new Usager(new UsagerId("U1"), Formule.A_LA_COURSE, caution);
            Velo velo = velo("V1", 80);
            refuseAvec(LocationRefusee.class, () -> usager.louer(LOCATION, velo, DEBUT, true));
            attendu(true, velo.locationEnCours().isEmpty());
        });
        verifier("ACL3", "un code PaySûr inconnu n'accorde aucune autorisation", () -> {
            refuseAvec(IllegalArgumentException.class, () -> new TraductionCautionPaySur().traduire(
                    new ReponseCautionPaySur("UNKNOWN", 15000, DEBUT.plusSeconds(3600))));
        });
        verifier("ACL4", "un montant externe différent de 150 euros est refusé", () -> {
            refuseAvec(IllegalArgumentException.class, () -> new TraductionCautionPaySur().traduire(
                    new ReponseCautionPaySur("AUTHORIZED", 14999, DEBUT.plusSeconds(3600))));
        });
        verifier("DS1", "la sélection croise les droits et l'état physique sans modifier les vélos", () -> {
            Usager usager = usager("U1", Formule.A_LA_COURSE);
            Velo disponible = velo("V1", 80);
            Velo vide = velo("V2", 19);
            Velo panne = velo("V3", 80);
            panne.mettreHorsService(DEBUT);
            Velo ancien = new Velo(new VeloId("V4"), new BatterieId("BAT4"),
                    releve("V4", DEBUT.minusSeconds(301), 80, true, BORNE_GARE, false));
            attendu(List.of(disponible.id()), new VelosLouablesPour().calculer(
                    usager, List.of(disponible, vide, panne, ancien, disponible), DEBUT));
            attendu(true, disponible.locationEnCours().isEmpty());
            attendu(true, usager.locationEnCours().isEmpty());
        });
        verifier("DS2", "un usager bloqué ou sans caution valide ne reçoit aucun vélo", () -> {
            Usager usager = usager("U1", Formule.A_LA_COURSE);
            List<Velo> candidats = List.of(velo("V1", 80));
            usager.bloquerPourImpaye(LOCATION);
            attendu(List.of(), new VelosLouablesPour().calculer(usager, candidats, DEBUT));
            usager.regulariserImpayes(true);
            usager.actualiserCaution(new Caution(new Montant(15000), DEBUT, true));
            attendu(List.of(), new VelosLouablesPour().calculer(usager, candidats, DEBUT));
        });
        verifier("DS3", "le quota de l'usager exclut aussi un second vélo encore disponible", () -> {
            Usager usager = usager("U1", Formule.A_LA_COURSE);
            Velo premier = velo("V1", 80);
            Velo second = velo("V2", 80);
            usager.louer(LOCATION, premier, DEBUT, true);
            attendu(List.of(), new VelosLouablesPour().calculer(usager, List.of(second), DEBUT));
            attendu(true, second.estLouable(DEBUT));
        });
        verifier("POL1", "la policy transforme DebitRefuse en CompteBloque et bloque les départs", () -> {
            Usager usager = usager("U1", Formule.A_LA_COURSE);
            attendu(new CompteBloque(usager.id(), LOCATION), new BlocageApresDebitRefuse().quand(
                    new DebitRefuse(usager.id(), LOCATION, new Montant(250)), usager));
            attendu(true, usager.estBloquePourImpaye());
            refuseAvec(LocationRefusee.class, () -> usager.louer(LOCATION, velo("V1", 80), DEBUT, true));
        });
        verifier("POL2", "un événement destiné à un autre usager ne bloque pas le compte", () -> {
            Usager usager = usager("U1", Formule.A_LA_COURSE);
            refuseAvec(IllegalArgumentException.class, () -> new BlocageApresDebitRefuse().quand(
                    new DebitRefuse(new UsagerId("U2"), LOCATION, new Montant(250)), usager));
            attendu(false, usager.estBloquePourImpaye());
        });
        verifier("POL3", "recevoir deux fois le même refus conserve le blocage jusqu'au règlement", () -> {
            Usager usager = usager("U1", Formule.A_LA_COURSE);
            DebitRefuse evenement = new DebitRefuse(usager.id(), LOCATION, new Montant(250));
            BlocageApresDebitRefuse policy = new BlocageApresDebitRefuse();
            policy.quand(evenement, usager);
            policy.quand(evenement, usager);
            refuseAvec(LocationRefusee.class, () -> usager.regulariserImpayes(false));
            attendu(true, usager.estBloquePourImpaye());
            usager.regulariserImpayes(true);
            attendu(false, usager.estBloquePourImpaye());
        });
    }

    private static void facturationEtExploitation() {
        titre("Facturation de la course et vélo vu par l'atelier");
        verifier("FAC1", "un débit accepté produit CourseReglee", () -> {
            CourseFacturee course = new CourseFacturee(locationTerminee(Formule.A_LA_COURSE, 14), new Montant(310));
            attendu(new CourseReglee(new UsagerId("U1"), LOCATION, new Montant(310)), course.enregistrerDebitAccepte());
            attendu(EtatCourse.REGLEE, course.etat());
        });
        verifier("FAC1", "une course déjà réglée ne peut être ni débitée ni refusée une seconde fois", () -> {
            CourseFacturee course = new CourseFacturee(locationTerminee(Formule.A_LA_COURSE, 14), new Montant(310));
            course.enregistrerDebitAccepte();
            refuseAvec(IllegalStateException.class, course::enregistrerDebitAccepte);
            refuseAvec(IllegalStateException.class, course::enregistrerDebitRefuse);
            attendu(EtatCourse.REGLEE, course.etat());
        });
        verifier("FAC2", "un débit refusé produit DebitRefuse et rend la course impayée", () -> {
            CourseFacturee course = new CourseFacturee(locationTerminee(Formule.A_LA_COURSE, 10), new Montant(250));
            attendu(new DebitRefuse(new UsagerId("U1"), LOCATION, new Montant(250)), course.enregistrerDebitRefuse());
            attendu(EtatCourse.IMPAYEE, course.etat());
            attendu(new CourseReglee(new UsagerId("U1"), LOCATION, new Montant(250)), course.regulariser());
        });
        verifier("FAC2", "seule une course impayée peut être régularisée", () -> {
            CourseFacturee course = new CourseFacturee(locationTerminee(Formule.A_LA_COURSE, 10), new Montant(250));
            refuseAvec(IllegalStateException.class, course::regulariser);
            attendu(EtatCourse.A_DEBITER, course.etat());
        });
        verifier("EXP1", "un même cadre, deux modèles : non louable à 10 % mais disponible pour l'atelier", () -> {
            Velo louable = velo("4417", 10);
            fr.td.exploitation.Velo atelier = new fr.td.exploitation.Velo(new VeloId("4417"));
            attendu(louable.id(), atelier.id());
            attendu(false, louable.estLouable(DEBUT));
            attendu(true, atelier.estDisponible());
        });
        verifier("EXP2", "un vélo déposé à l'atelier n'y entre pas deux fois et redevient disponible en sortant", () -> {
            fr.td.exploitation.Velo atelier = new fr.td.exploitation.Velo(new VeloId("4417"));
            TechnicienId mehdi = new TechnicienId("Mehdi");
            attendu(new fr.td.exploitation.VeloDeposeALAtelier(atelier.id(), mehdi, DEBUT),
                    atelier.deposerALAtelier(mehdi, DEBUT));
            attendu(false, atelier.estDisponible());
            refuseAvec(IllegalStateException.class, () -> atelier.deposerALAtelier(mehdi, DEBUT));
            attendu(new fr.td.exploitation.VeloSortiDeLAtelier(atelier.id(), mehdi, DEBUT.plusSeconds(3600)),
                    atelier.sortirDeLAtelier(DEBUT.plusSeconds(3600)));
            attendu(true, atelier.estDisponible());
            refuseAvec(IllegalStateException.class, () -> atelier.sortirDeLAtelier(DEBUT.plusSeconds(7200)));
        });
    }

    private static void scenarios() {
        titre("Situations vécues du dossier client");
        verifier("SC1", "Emma : Gare 8 h 15, station pleine 8 h 38, Halles 8 h 47", () -> {
            Usager emma = usager("Emma", Formule.ABONNEMENT_MENSUEL);
            Velo velo = velo("V1", 80);
            attendu(List.of(velo.id()), new VelosLouablesPour().calculer(emma, List.of(velo), DEBUT));
            attendu(new LocationCommencee(emma.id(), LOCATION, velo.id(), Formule.ABONNEMENT_MENSUEL, DEBUT),
                    emma.louer(LOCATION, velo, DEBUT, true));
            StationId hotelDeVille = new StationId("HOTEL-DE-VILLE");
            attendu(new GratuiteStationPleineAccordee(emma.id(), LOCATION, hotelDeVille, 15),
                    emma.signalerStationPleine(hotelDeVille, true));
            LocationTerminee terminee = emma.restituer(velo, retour(velo, DEBUT.plusSeconds(32 * 60)));
            attendu(15, terminee.minutesOffertes());
            attendu(new Montant(0), PRIX.montant(terminee, TARIF));
            attendu(true, velo.estLouable(DEBUT.plusSeconds(32 * 60)));
        });
        verifier("SC2", "vélo 4417 : deux usagers le signalent, location refusée, puis contrôle atelier", () -> {
            Instant mardi = Instant.parse("2026-11-10T08:00:00Z");
            Velo velo = new Velo(new VeloId("4417"), new BatterieId("BAT-4417"),
                    releve("4417", mardi, 80, true, BORNE_GARE, false));
            attendu(true, velo.signaler(new UsagerId("U1"), mardi).isEmpty());
            VeloMisHorsService horsService = velo.signaler(new UsagerId("U2"), mardi.plus(Duration.ofHours(8))).orElseThrow();
            attendu(VeloMisHorsService.Motif.DEUX_SIGNALEMENTS, horsService.motif());
            Usager troisieme = usager("U3", Formule.A_LA_COURSE);
            refuseAvec(LocationRefusee.class, () -> troisieme.louer(LOCATION, velo, mardi.plus(Duration.ofHours(8)), true));
            attendu(true, troisieme.locationEnCours().isEmpty());
            attendu(new VeloRemisEnCirculation(velo.id(), new TechnicienId("Mehdi")),
                    velo.controlerAAtelier(new TechnicienId("Mehdi"), true));
            Instant lendemain = mardi.plus(Duration.ofDays(1));
            velo.actualiserTelemetrie(releve("4417", lendemain, 90, true, BORNE_GARE, false));
            attendu(true, velo.estLouable(lendemain));
        });
        verifier("SC3", "Malik : caution refusée en route, débit refusé, compte bloqué par la policy, puis régularisation", () -> {
            Usager malik = usager("Malik", Formule.A_LA_COURSE);
            TraductionCautionPaySur acl = new TraductionCautionPaySur();
            Velo velo = velo("V1", 80);
            malik.louer(LOCATION, velo, DEBUT, true);
            malik.actualiserCaution(acl.traduire(new ReponseCautionPaySur("EXPIRED_CARD", 15000, DEBUT)));
            Instant fin = DEBUT.plusSeconds(600);
            LocationTerminee terminee = malik.restituer(velo, retour(velo, fin));
            CourseFacturee course = new CourseFacturee(terminee, PRIX.montant(terminee, TARIF));
            attendu(new Montant(250), course.montant());
            DebitRefuse refus = course.enregistrerDebitRefuse();
            attendu(new CompteBloque(malik.id(), LOCATION), new BlocageApresDebitRefuse().quand(refus, malik));
            refuseAvec(LocationRefusee.class, () -> malik.louer(new LocationId("L2"), velo, fin, true));
            course.regulariser();
            malik.regulariserImpayes(true);
            malik.actualiserCaution(acl.traduire(new ReponseCautionPaySur("AUTHORIZED", 15000, fin.plusSeconds(86400))));
            malik.louer(new LocationId("L2"), velo, fin, true);
        });
    }

    private static Velo velo(String cadre, int batterie) {
        return new Velo(new VeloId(cadre), new BatterieId("BAT-" + cadre),
                releve(cadre, DEBUT, batterie, true, BORNE_GARE, false));
    }

    private static Telemetrie releve(String cadre, Instant date, int batterie,
                                     boolean verrouille, BorneId borne, boolean anomalie) {
        return new Telemetrie(new VeloId(cadre), date, new PourcentageBatterie(batterie),
                GARE, verrouille, borne, anomalie);
    }

    private static Telemetrie retour(Velo velo, Instant fin) {
        return new Telemetrie(velo.id(), fin, new PourcentageBatterie(70), HALLES, true, BORNE_HALLES, false);
    }

    private static Usager usager(String id, Formule formule) {
        return new Usager(new UsagerId(id), formule,
                new Caution(new Montant(15000), DEBUT.plus(Duration.ofDays(30)), true));
    }

    private static LocationTerminee locationTerminee(Formule formule, int minutes) {
        Usager usager = usager("U1", formule);
        Velo velo = velo("V1", 80);
        usager.louer(LOCATION, velo, DEBUT, true);
        return usager.restituer(velo, retour(velo, DEBUT.plusSeconds(minutes * 60L)));
    }

    /** Conserve Verificateur fourni intact et rend les échecs visibles au processus. */
    private static void verifier(String code, String description, Verificateur.Verification action) {
        Verificateur.verifier(code, description, () -> {
            try { action.executer(); }
            catch (Exception | Error echec) { echecs++; throw echec; }
        });
    }

    private static void refuseAvec(Class<? extends RuntimeException> type, Runnable action) {
        refuse(() -> {
            try { action.run(); }
            catch (RuntimeException refus) {
                if (!type.isInstance(refus)) {
                    throw new AssertionError("Refus attendu : " + type.getSimpleName()
                            + ", obtenu : " + refus.getClass().getSimpleName(), refus);
                }
                throw refus;
            }
        });
    }
}
