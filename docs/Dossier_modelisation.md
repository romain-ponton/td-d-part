# Dossier de modélisation — VéloCité

Version 4 du 24 novembre 2026 (fin du jour 3), alignée sur `Consignes/Modele_Dossier_de_modelisation.docx`
et sur les sujets VéloCité J1, J2 et J3.
Sujet : VéloCité. Équipe : Romain Ponton, Raphaël Portailler et David Sun. Code : https://github.com/romain-ponton/td-d-part.

Source métier : le dossier client VéloCité, sections 1 à 12, identique aux
jours 1, 2 et 3. Les règles V1 à V18 priment sur les entretiens.

Attendus couverts : J1 (glossaire, hypothèses, modèle v1, code vérifié),
J2 (Event Storming, contextes, grille de décision, context map, ACL, événements
du core, deux constats) et J3 (invariants et règles de processus, canvas de
l'agrégat principal, autres agrégats, domain service, policy, SC1 à SC3 copiés
du code, troisième constat). Les contrats externes sont simulés : aucun
fournisseur n'est appelé. Aucune photo réelle du mur d'Event Storming ni du
dessin du modèle n'a été fournie : les figures sont des schémas reconstitués.

Le code suit le découpage du dossier : un package par contexte (`fr.td.location`
pour le core, `fr.td.facturation`, `fr.td.exploitation`, `fr.td.integration`),
chaque commande acceptée renvoie un événement au passé, et 68 vérifications
réussissent.

## 1. Le domaine — J1

### Répartition des neuf sections

Répartition de travail et de présentation : trois sections par personne. Chaque
membre peut relire l'ensemble du dossier et reprendre le code partagé.

| Membre | Sections |
| --- | --- |
| Romain Ponton | 1. Domaine ; 2. Glossaire ; 3. Sous-domaines |
| Raphaël Portailler | 4. Bounded contexts ; 5. Context map ; 6. Modèle du cœur |
| David Sun | 7. Scénarios ; 8. Évolution du modèle ; 9. Hypothèses et questions ouvertes |

VéloCité exploite pour Tours 600 vélos électriques, 80 stations et 1 200 bornes.
Ses 14 000 usagers, dont 5 000 abonnés, réalisent environ 3 000 locations par jour.
La supervision suit une télémétrie toutes les deux minutes ; six techniciens entretiennent les vélos.
Deux camionnettes rééquilibrent le réseau la nuit ; la métropole révise les tarifs chaque année.
Le système doit surtout proposer des vélos réellement utilisables, évoluer pendant les sept ans du contrat et améliorer la disponibilité au centre le matin.

| Acteur | Usage du système |
| --- | --- |
| Usager | Louer, réserver, signaler panne ou station pleine, gérer sa formule |
| Superviseur | Suivre la flotte, mettre hors service, déclencher une intervention |
| Chauffeur | Réaliser une course de redistribution nocturne |
| Technicien | Intervenir, contrôler à l'atelier, échanger les batteries |
| Service client | Répondre et corriger une facturation |
| Responsable de l'offre | Paramétrer les formules et les tarifs |
| Direction et finance | Suivre les indicateurs et produire le rapport trimestriel |

| Système externe | Échange | Traduction retenue dans le prototype |
| --- | --- | --- |
| Voltrak | Relevés, codes d'anomalie et confirmation de déverrouillage | `Telemetrie`, `anomalieDetectee`, booléen de déverrouillage confirmé |
| PaySûr | Pré-autorisation, renouvellement de caution et résultat de débit | `Caution` et `Montant` via l'ACL ; débit accepté ou refusé sur `CourseFacturee` |
| NotiFlash | Notifications mobiles et SMS | Réception de fermeture simulée ; aucun envoi réel |

Priorités : ne jamais proposer un mauvais vélo ; rendre les tarifs et règles
évolutifs ; assurer des vélos là où les usagers en ont besoin. Les boîtiers,
les plateformes externes, la comptabilité complète et la gestion du personnel
ne sont pas développés.

## 2. Le glossaire — J1, regroupement par contexte au J2

Les termes métier proviennent des entretiens, règles et précisions du dossier
client. Les identifiants et paramètres typés explicitent leur représentation Java.

| Contexte | Terme / Java | Définition métier | Exemple concret | Mots à éviter | Règles / source |
| --- | --- | --- | --- | --- | --- |
| Location | Usager / `Usager`, `UsagerId` | Personne inscrite pouvant utiliser le service | Emma | client, cycliste | V2, V3, V17 ; entretien Nathalie |
| Location | Location / `Location`, `LocationId` | Utilisation entre déverrouillage et fin confirmée ou panne | Emma, 8 h 15–8 h 47 | course facturée, réservation | V3, V8, V12 |
| Location | Formule / `Formule` | Choix entre course, abonnement mensuel et annuel | Abonnement mensuel | catégorie libre | V1 |
| Location | Location commencée / `LocationCommencee` | Événement : déverrouillage accepté d'un vélo louable | Emma, Gare, 8 h 15 | réservation | V2 à V5 |
| Location | Location terminée / `LocationTerminee` | Événement : fin confirmée à une borne ou par panne, avec les minutes offertes | Emma, Halles, 8 h 47 | course facturée | V8, V12 |
| Location | Vélo mis hors service / `VeloMisHorsService` | Événement : le vélo ne peut plus être loué avant contrôle atelier | Deuxième signalement du 4417 | batterie faible | V11, V13 |
| Location | Abonné | Usager disposant d'un abonnement mensuel ou annuel | Emma | tout usager | V1, V9 |
| Location | Réservation | Droit temporaire d'un usager sur un vélo pendant dix minutes | Vélo Gare avant départ | location, blocage de compte | V6 |
| Location | Réservation expirée | Réservation non suivie d'un déverrouillage dans son délai | Non-retrait après dix minutes | annulation pour panne | V7 ; précisions |
| Location | Réservation annulée pour panne / ReservationAnnuleePourPanne | Fait distinguant une annulation imputable au service d'une expiration imputable au non-retrait | Vélo réservé devenu hors service après deux minutes | réservation expirée | H1 |
| Location | Annulation après panne / AnnulationReservationApresPanne | Policy qui annule la réservation en cours du vélo mis hors service, sans changer son vélo de référence | R1 annulée, aucun report sur V2 | report automatique | H1 |
| Location | Vélo / `Velo`, `VeloId` | Vélo identifié par son numéro de cadre, qui reste le même lors d'un échange de batterie | Cadre 4417 | batterie, boîtier | Précisions Vélo |
| Location | Batterie / `BatterieId` | Batterie amovible ayant son propre numéro | BAT-4417 déplacée sur 5120 | numéro de cadre | Précisions Vélo ; H3 |
| Location | Niveau de batterie / `PourcentageBatterie` | Charge issue de la dernière télémétrie, en pourcentage | 20 % | autonomie estimée | V4 |
| Location | Disponible en supervision / `estLouable()` | Vélo à une borne, chargé, connu récemment, non loué et non hors service ; les réservations seront aussi à intégrer | Gare, 80 %, relevé récent | disponible atelier | V3 à V6, V11 |
| Exploitation | Disponible atelier / `fr.td.exploitation.Velo.estDisponible()` | Vélo qui n'est pas à l'atelier, quel que soit son niveau de batterie | Vélo à 10 % hors atelier | louable | Entretien Mehdi ; deuxième modèle du mot Vélo |
| Location | Télémétrie / `Telemetrie` | Relevé Voltrak de position, charge, cadenas et anomalie éventuelle | Message du boîtier à 8 h 14 | état saisi à la main | V4, V5, V8, V11 |
| Location | Position / `Position` | Coordonnées transmises par le boîtier | Latitude et longitude à Tours | borne, station | Précisions Télémétrie |
| Location | Cadenas | Verrou dont l'état est confirmé par le boîtier | Verrouillé à HALLES-01 | confirmation utilisateur seule | V8 |
| Location | Station / `StationId` | Emplacement regroupant 8 à 25 bornes | Gare, Halles | borne, position | Précisions Station |
| Location | Borne / `BorneId` | Point qui accueille, verrouille et recharge un vélo | GARE-01 | station entière | V3, V8 |
| Location | Station pleine | Station sans borne libre au moment du signalement | Hôtel de Ville à 8 h 38 | station fermée | V10 |
| Location | Station fermée | Station retirée du service par VéloCité | Halles en travaux | station pleine | V16 |
| Exploitation | Hors service / `EtatVelo.HORS_SERVICE` | Vélo interdit à la location jusqu'au contrôle atelier | Cadre 4417 signalé | batterie faible seule | V11, V13 |
| Exploitation | Signalement / `signaler()` | Déclaration d'anomalie par un usager identifié | Frein qui frotte | code Voltrak | V11 |
| Exploitation | Panne en trajet / `signalerPanne()` | Panne signalée pendant une location, qui la termine sur place | Frein inutilisable en route | restitution à une borne | V12 |
| Exploitation | Intervention | Mission attribuée à un technicien sur un secteur et une journée | Changement de plaquettes | course facturée | V11, V14 |
| Exploitation | Technicien / `TechnicienId` | Professionnel qui intervient et confirme le contrôle atelier | Mehdi | usager | V13, V14 |
| Exploitation | Contrôle atelier / `controlerAAtelier()` | Contrôle obligatoire avant retour en circulation | Freins vérifiés | recharge automatique | V13 |
| Exploitation | Course de redistribution | Aller-retour de camionnette entre stations à rééquilibrer | Périphérie vers centre | location, ligne facturée | Entretien Julien ; V15 |
| Exploitation | Objectif de remplissage | Nombre cible de vélos fixé pour une station | Objectif de Gare le matin | capacité totale | V15 |
| Offre et facturation | Caution / `Caution` | Pré-autorisation de 150 euros, sans débit tant que le vélo n'est pas perdu | Caution de Malik | paiement de la course | V2, V18 |
| Offre et facturation | Course facturée / `CourseFacturee` | Ligne facturée d'une location terminée, débitée une seule fois | 14 min = 3,10 euros | course de redistribution | Entretien Olivier ; V9, V17 |
| Offre et facturation | Prix de la course / `CalculDuPrixDeLaCourse` | Calcul du montant à partir de la location terminée et du tarif en vigueur | 32 min abonné, 15 min offertes : 0 euro | prix stocké dans la location | V9, V10, V12, V16 ; domain service |
| Offre et facturation | Montant / `Montant` | Valeur en centimes d'euro utilisée dans les calculs | 15000 centimes | nombre flottant d'euros | V2, V9 ; format PaySûr |
| Offre et facturation | Tarif / `Tarif` | Paramètres du calcul de la course | 100 centimes + 15 par minute | constante dispersée | V9 ; priorité 2 |
| Offre et facturation | Gratuité station pleine | Quinze minutes offertes au plus une fois par location | Emma à Hôtel de Ville | arrêt du compteur | V10 |
| Offre et facturation | Crédit de fermeture | Quinze minutes distinctes du droit station pleine | Halles fermée | utilisation du droit V10 | V16 |
| Offre et facturation | Compte bloqué / `bloquerPourImpaye()`, `CompteBloque` | Compte ne pouvant plus louer ou réserver jusqu'au règlement | Débit refusé par PaySûr | vélo hors service | V17 |
| Location | Vélos louables pour un usager / `VelosLouablesPour` | Calcul des identifiants proposés en croisant les droits de l'usager et l'état des vélos | Aucun vélo proposé à Malik bloqué | réservation implicite | V2–V5, V17 ; domain service |
| Offre et facturation | Débit refusé / `DebitRefuse` | Événement qui identifie l'usager, la course et le montant du débit échoué | Refus de débit de 2,50 euros | caution expirée | V17 |
| Offre et facturation | Blocage après débit refusé / `BlocageApresDebitRefuse` | Policy qui transmet le refus au bon agrégat Usager | Malik bloqué après sa course | décision dans l'adaptateur | V17 |
| Intégrations | Traduction de caution PaySûr / `TraductionCautionPaySur` | ACL qui transforme les codes et centimes du partenaire en Caution et Montant | AUTHORIZED → caution autorisée | code partenaire dans le cœur | V2 ; nouveau modèle, section 5 |

Entités : Usager, Vélo, Location et Réservation (identités stables malgré leurs évolutions).
La batterie a également une identité métier ; ce prototype n'en code que la
référence `BatterieId`, sans son cycle complet de maintenance.
Value objects : identifiants, Position, PourcentageBatterie, Montant, Caution,
Tarif et Telemetrie. Ils comparent leurs valeurs et valident leur construction.

## 3. Les sous-domaines — J2

| Sous-domaine | Type | Justification |
| --- | --- | --- |
| Disponibilité et location | Core | Éviter les vélos vides, introuvables ou en panne répond à la première priorité. |
| Redistribution | Core | La disponibilité par station au matin différencie le service (priorité 3). |
| Maintenance | Supporting | Indispensable à la disponibilité ; cycle propre d'interventions et de contrôle. |
| Offre et tarification | Supporting | Tarifs municipaux annuels et formules évolutives, priorité 2. |
| Télémétrie et commande connectée | Supporting | Traduit les échanges Voltrak au profit du cœur sans développer la plateforme. |
| Paiement et notifications | Generic | Contrats externes imposés, à intégrer et traduire. |

### Grille de décision demandée par le nouveau modèle

C1 : complexité des règles ; C2 : valeur stratégique ; C3 : durée de vie ;
C4 : volatilité des règles ; C5 : connaissance du métier ; C6 : intégrations.
Chaque note va de 0 à 2. Un total de 0 à 4 conduit à faire simple, de 5 à 8
à un modèle léger, de 9 à 12 au DDD complet. Une note de 0 en C5 interdit le
DDD complet, même si le total atteint 9.

| Contexte | C1 | C2 | C3 | C4 | C5 | C6 | Total | Décision |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Location (avec la disponibilité des vélos) | 2 | 2 | 2 | 2 | 1 | 2 | 11 | DDD complet pour protéger le cycle, les droits et le vélo proposé |
| Exploitation | 2 | 2 | 2 | 1 | 1 | 1 | 9 | DDD complet ciblé sur la redistribution et les invariants terrain |
| Offre et facturation | 1 | 1 | 2 | 2 | 1 | 1 | 8 | Modèle léger, calculs métier typés et tarifs paramétrés |
| Intégrations | 0 | 0 | 2 | 1 | 1 | 2 | 6 | Modèle léger, adaptateurs et traductions explicites |

Justification des notes : C3 vaut 2 partout, puisque le contrat dure sept ans.
C5 vaut 1 : le dossier est détaillé, mais les hypothèses et l'absence d'atelier
avec les experts limitent notre connaissance. C1/C2 sont élevés pour les
invariants de location, la disponibilité et la redistribution. Les tarifs
municipaux et futures offres justifient C4 élevé dans Offre ; leur calcul
arithmétique reste plus simple que le cycle des locations. Intégrations n'a
pas de décision métier propre (C1/C2 = 0), mais plusieurs partenaires imposés
(C6 = 2). Les décisions indiquent l'investissement de conception recommandé,
sans prétendre que toute cette infrastructure existe dans le prototype.
Au J3, Disponibilité a été regroupée avec Location (voir section 8.2) :
la ligne unique reprend les notes les plus hautes des deux anciennes lignes.

### Positionnement complémentaire des sous-domaines

Le Core Domain Chart ci-dessous complète la grille ; il ne remplace pas ses six critères.

| Sous-domaine | Complexité /5 et justification | Différenciation /5 et justification |
| --- | --- | --- |
| Disponibilité et location | 4 : temps, concurrence, réservations, compte et état physique | 5 : fiabilité du vélo proposé |
| Redistribution | 5 : objectifs de 80 stations, deux véhicules, fenêtre nocturne | 5 : réseau disponible au bon endroit |
| Maintenance | 3 : signalements, secteurs, quotas et batterie amovible | 3 : efficacité locale de remise en circulation |
| Offre et tarification | 3 : règles croisées de gratuités et révision annuelle | 2 : tarifs décidés par la métropole |
| Intégrations | 3 : volume et formats de partenaires imposés | 1 : fournisseurs existants |

```mermaid
quadrantChart
    title Core Domain Chart
    x-axis Complexité faible --> Complexité forte
    y-axis Différenciation faible --> Différenciation forte
    Disponibilité et location: [0.8, 0.95]
    Redistribution: [0.95, 0.95]
    Maintenance: [0.6, 0.6]
    Offre et tarification: [0.6, 0.4]
    Intégrations: [0.6, 0.2]
```

## 4. Les bounded contexts — J2, ajusté au J3

Chaque contexte a son package dans le code. Le package `fr.td.domaine` du
jour 1 a été supprimé ; les classes ont été déplacées dans leur contexte.

| Contexte | Package | Classes principales |
| --- | --- | --- |
| Location (core) | `fr.td.location` | Usager, Location, Velo, Reservation, Telemetrie, VelosLouablesPour, AnnulationReservationApresPanne, événements du core |
| Offre et facturation | `fr.td.facturation` | Tarif, CalculDuPrixDeLaCourse, CourseFacturee, DebitRefuse, CourseReglee, BlocageApresDebitRefuse |
| Exploitation | `fr.td.exploitation` | Velo (modèle atelier), VeloDeposeALAtelier, VeloSortiDeLAtelier |
| Intégrations | `fr.td.integration` | ReponseCautionPaySur, TraductionCautionPaySur |

Les dépendances ne vont que dans un sens : facturation, exploitation et
intégrations connaissent le core par ses identifiants, ses value objects et
ses événements ; le core ne connaît aucun autre package.

Un mot, deux modèles : « Vélo ». `fr.td.location.Velo` sait s'il est louable
(borne, 20 %, télémétrie de moins de 5 minutes, pas hors service).
`fr.td.exploitation.Velo` sait seulement s'il est à l'atelier : pour Mehdi, un
vélo disponible est un vélo qui n'est pas à l'atelier, chargé ou non. Les deux
classes partagent `VeloId`, pas un objet (vérification EXP1).

### Le mur d'Event Storming

La photo du mur final n'a pas été fournie. Le schéma suivant est une
reconstitution à partir du dossier et de SC3, pas une photo d'un atelier.
La photo réelle pourra être ajoutée ici, et les phases intermédiaires en annexe.

![Reconstitution du flux de Malik et de la policy de blocage](figures/event-storming.png)

### Contextes, responsabilités, langage et acteurs

| Contexte | Ce qu'il fait et ce qu'il ne fait pas | Son langage (3 à 5 termes) | Ses acteurs |
| --- | --- | --- | --- |
| Location | Décide si un vélo est louable et protège les droits et le cycle de location ; ne calcule pas le prix et ne parle pas le protocole Voltrak | Usager, location, vélo louable, réservation, télémétrie | Usager, superviseur, service client |
| Exploitation | Organise l'atelier et la redistribution ; ne décide pas qu'un vélo est louable et ne facture pas | Atelier, technicien, intervention, secteur, redistribution | Technicien, chef d'atelier, chauffeur |
| Offre et facturation | Paramètre les tarifs, calcule le prix et suit le débit de chaque course ; ne débite pas directement les cartes | Tarif, course facturée, débit, impayé, régularisation | Responsable de l'offre, finance, service client |
| Intégrations | Traduit les contrats externes ; ne fixe ni quotas ni prix métier | Réponse, autorisation, relevé, code d'erreur, notification | Systèmes Voltrak, PaySûr et NotiFlash |

Les frontières suivent les changements de langage (« disponible » pour la
supervision et pour l'atelier, « course » pour la facturation et pour la
redistribution), les experts (Julien, Mehdi, Camille et Olivier), les cycles
de vie et les décisions protégées.

### Contrats des contextes

| Canvas | Location | Exploitation | Offre et facturation | Intégrations |
| --- | --- | --- | --- | --- |
| Raison d'être | Ne jamais proposer un mauvais vélo et protéger le cycle de location | Remettre les vélos en état et rééquilibrer les stations | Calculer et encaisser les courses, gérer les impayés | Traduire Voltrak, PaySûr et NotiFlash |
| Classification | Core | Supporting pour l'atelier ; core pour la redistribution (V15, à coder) | Supporting | Generic |
| Langage | Usager, location, vélo louable, réservation, télémétrie | Atelier, technicien, intervention, secteur, redistribution | Tarif, course facturée, débit, impayé | Relevé, anomalie, autorisation, débit, notification |
| Décisions | V2 à V8, V10, V11, V13, V16, V17 | V14, V15 | V9 (prix), V17 (débit refusé), V18 à venir | Traduction des contrats externes |
| Reçoit | Relevés et cautions traduits, CompteBloque via la policy, contrôle atelier | VeloMisHorsService, signalements | LocationTerminee, résultats de débit traduits | Messages partenaires, demandes de déverrouillage, de débit et de notification |
| Émet | LocationCommencee, LocationTerminee, VeloMisHorsService, ReservationExpiree… | VeloDeposeALAtelier, VeloSortiDeLAtelier | CourseReglee, DebitRefuse | Caution, relevés traduits, accusés |
| Questions | Concurrence V3/V6 et délai V18 | Affectation par secteur et objectifs | Version de tarif applicable, réclamations | Idempotence et erreurs partenaires |

## 5. La context map — J2, ajustée au J3

Toutes les flèches vont de l'amont U vers l'aval D. Les échanges en retour
sont des contrats distincts. Les intégrations traduisent les formats externes.

```mermaid
flowchart LR
    Voltrak["Voltrak externe"] -->|"U → D · ACL · relevés et confirmations"| Integrations["Intégrations"]
    PaySur["PaySûr externe"] -->|"U → D · ACL · cautions et débits"| Integrations
    NotiFlash["NotiFlash externe"] -->|"U → D · Conformist · accusés"| Integrations
    Integrations -->|"U → D · Customer/Supplier · télémétrie et caution"| Location["Location (core)"]
    Integrations -->|"U → D · Customer/Supplier · résultats de débit"| Facturation["Offre et facturation"]
    Location -->|"U → D · Customer/Supplier · LocationTerminee"| Facturation
    Facturation -->|"U → D · Customer/Supplier · DebitRefuse puis blocage"| Location
    Location -->|"U → D · Customer/Supplier · VeloMisHorsService"| Exploitation["Exploitation"]
    Exploitation -->|"U → D · Customer/Supplier · contrôle atelier, station fermée"| Location
    Location -->|"U → D · Customer/Supplier · demande de déverrouillage"| Integrations
    Facturation -->|"U → D · Customer/Supplier · demande de débit"| Integrations
    Exploitation -->|"U → D · Customer/Supplier · notifications"| Integrations
```

| Relation | Pourquoi |
| --- | --- |
| Voltrak → Intégrations, ACL | Les codes E-07/E-12 et le protocole restent hors du domaine ; le core reçoit une anomalie traduite. Voltrak est identique pour toutes les villes : on ne peut pas le changer, on s'en protège. |
| PaySûr → Intégrations, ACL | AUTHORIZED, EXPIRED_CARD et les centimes deviennent une `Caution` et un `Montant` ; un code inconnu est refusé (ACL codée). |
| NotiFlash → Intégrations, Conformist | Le protocole d'accusé est imposé et ne porte aucun concept métier à protéger. |
| Intégrations → Location et Facturation, Customer/Supplier | Les contextes demandent des données normalisées, sans jargon partenaire. |
| Location → Facturation, Customer/Supplier | La facturation consomme `LocationTerminee` (durée, formule, minutes offertes) pour calculer la course. |
| Facturation → Location, Customer/Supplier | Un `DebitRefuse` déclenche la policy qui envoie `bloquerPourImpaye()` à l'Usager (V17). |
| Location → Exploitation, Customer/Supplier | `VeloMisHorsService` déclenche l'intervention d'un technicien (V11). |
| Exploitation → Location, Customer/Supplier | Le contrôle atelier remet le vélo en circulation (V13) ; une fermeture de station ouvre un crédit V16. |
| Location / Facturation / Exploitation → Intégrations, Customer/Supplier | Ces contextes expriment les demandes ; les adaptateurs traduisent les appels aux partenaires. |

Les interfaces mobile/web (C1), la protection des données (C3), l'équipe et le
calendrier (C4) sont des contraintes du futur produit ; le livrable actuel est
le modèle Java du TD, sans connexion partenaire ni stockage de géolocalisation.

### L'ACL codée

| Système externe | Ce qu'il envoie (ses mots) | Ce que le cœur reçoit (nos mots) | Où se fait la traduction |
| --- | --- | --- | --- |
| PaySûr | ReponseCautionPaySur : code AUTHORIZED ou EXPIRED_CARD, montantCentimes = 15000, expiration | Caution(Montant(15000), expiration, autorisee), avec les invariants V2 | fr.td.integration.TraductionCautionPaySur.traduire() |

Un code inconnu lève `IllegalArgumentException` ; il n'est jamais transformé
en autorisation. Un montant différent de 150 euros est également refusé.
Les codes du partenaire restent dans l'adaptateur : les agrégats ne voient
que Caution et Montant. ACL1 à ACL4 vérifient les réponses positives,
négatives, inconnues et incohérentes ; SC3 utilise réellement cette ACL.

## 6. Le modèle du cœur — J3

Le contexte core retenu est Location, appuyé sur Disponibilité : il porte la
priorité 1 du client (« ne jamais proposer un mauvais vélo ») et la majorité
des invariants du dossier.

### Invariants et règles de processus

Un invariant doit être vrai à tout moment (« jamais », « au plus », « une seule
fois ») ; une règle de processus peut attendre un peu (« quand…, alors… ») et
devient une policy ou un délai.

| Règle | Nature | Formulation retenue |
| --- | --- | --- |
| V2 | Invariant | Jamais de départ sans caution valide de 150 euros |
| V3 | Invariant | Au plus une location en cours par usager ; un vélo n'a qu'une location en cours |
| V4, V5 | Invariant | Jamais de départ sous 20 % ni avec une télémétrie de plus de 5 minutes |
| V6 | Invariant | Un vélo réservé n'est jamais loué par un autre usager |
| V7 | Invariant | Pas de réservation pendant 7 jours après 3 expirations en 7 jours |
| V8 | Invariant | Une location ne se termine qu'après verrouillage confirmé à une borne |
| V10 | Invariant | Au plus une gratuité station pleine par location |
| V13 | Invariant | Jamais de retour en circulation sans contrôle atelier concluant |
| V14 | Invariant | Au plus dix interventions par technicien et par jour |
| V15 | Invariant | Jamais de location d'un vélo en cours de redistribution |
| V17 | Invariant | Jamais de location ni de réservation avec un compte bloqué |
| V9 | Processus | Quand une location se termine, alors calculer la course et demander son débit |
| V11 | Processus | Quand une anomalie ou un deuxième signalement en 24 h arrive, alors mettre hors service et missionner un technicien |
| V12 | Processus | Quand une panne est signalée en trajet, alors terminer sur place et mettre le vélo hors service |
| V16 | Processus | Quand une station ferme, alors prévenir les usagers en location et leur accorder 15 minutes |
| V17 | Processus | Quand un débit échoue, alors bloquer le compte (policy codée) |
| V18 | Processus (délai) | Quand 24 heures de location se sont écoulées, alors déclarer le vélo perdu, encaisser la caution et bloquer le compte |
| Précisions, H1 | Processus (délai) | Quand 10 minutes passent sans déverrouillage, alors la réservation expire ; quand le vélo réservé passe hors service, alors l'annuler |

Les invariants qui ont besoin des mêmes informations au même moment donnent
les agrégats : le compte de l'usager (V2, V3, V10, V17), l'état physique du
vélo (V4, V5, V8, V13), la réservation (V6, V7), le planning du technicien
(V14) et la redistribution (V15). Entre deux agrégats, seul un identifiant
circule.

### L'agrégat principal (codé) : Usager

| Rubrique | Contenu |
| --- | --- |
| Nom — la racine | `Usager`, identité et égalité sur `UsagerId` |
| Dedans — entités internes et value objects | Entité interne immuable `Location` (au plus une en cours) ; value objects `Caution`, `Formule`, `Montant` ; indicateur de blocage pour impayé |
| Invariants protégés | V2 : pas de départ sans caution valide · V3 : au plus une location en cours · V10 : une seule gratuité station pleine par location · V16 : crédit de fermeture distinct de V10, une fois par station · V17 : aucun départ si le compte est bloqué |
| Commandes reçues | `louer()`, `restituer()`, `signalerPanne()`, `signalerStationPleine()`, `prevenirFermeture()`, `actualiserCaution()`, `bloquerPourImpaye()`, `regulariserImpayes()` |
| Événements produits | `LocationCommencee`, `LocationTerminee` (restitution ou panne), `GratuiteStationPleineAccordee`, `CreditDeFermetureAccorde`, `CautionActualisee`, `CompteBloque`, `ImpayesRegularises` ; une commande refusée lève `LocationRefusee` sans changer l'état |
| Références | `VeloId` (agrégat Vélo, via `Location`), `LocationId`, `StationId` ; le Vélo est passé en paramètre de la commande, jamais conservé |
| Cycle de vie | Autorisé → bloqué pour impayé → régularisé ; sans location → location en cours → sans location |

Usager est l'agrégat principal : c'est lui qui protège le plus d'invariants et
qui reçoit la commande « Louer ». Aucun setter n'existe ; `locationEnCours()`
renvoie un `Optional` d'une `Location` immuable, que l'appelant ne peut pas
terminer lui-même. Chaque commande acceptée renvoie son événement (un record
nommé au passé) ; les informations venues d'ailleurs (date, télémétrie, caution
traduite) arrivent en paramètre. Chaque invariant a au moins deux
vérifications : la commande acceptée produit le bon événement, la commande qui
le violerait est refusée sans rien changer (V2, V3, V4, V5, V8, V10, V16, V17).

### Les autres agrégats

| Agrégat (sa racine) | Les invariants qu'il protège (avec le numéro des règles) |
| --- | --- |
| Vélo (`Velo`), codé | V4 : au moins 20 % ; V5 : relevé de 5 minutes au plus ; V8 : verrouillage confirmé à une borne ; V11 : hors service après anomalie ou deux usagers distincts en 24 h ; V13 : contrôle atelier avant remise en circulation |
| Réservation (`Reservation`), partiellement codé | Délai de dix minutes (`ReservationExpiree`) ; H1 : annulation pour panne distincte d'une expiration ; V6 (exclusivité) et V7 (sanction) à raccorder |
| Course facturée (`fr.td.facturation.CourseFacturee`), codé | Une course n'est débitée qu'une fois ; un refus rend la course impayée et produit `DebitRefuse` ; seule une course impayée se régularise (FAC1, FAC2) |
| Planning de technicien, à coder | V14 : au plus dix interventions par jour, regroupées par secteur |
| Redistribution, à coder | V15 : créneau de 1 h à 5 h, vélo transporté jamais louable |

Value objects utilisés : identifiants (`UsagerId`, `VeloId`, `LocationId`,
`ReservationId`, `BatterieId`, `BorneId`, `StationId`, `TechnicienId`),
`Position`, `PourcentageBatterie`, `Telemetrie`, `Montant`, `Caution`, `Tarif`.

### Canvas Vélo

| Rubrique | Modèle actuel |
| --- | --- |
| Racine | `Velo`, identité sur le numéro de cadre VeloId |
| Dedans | Dernière Telemetrie, BatterieId, signalements par usager, indicateur hors service, référence LocationId |
| Invariants | V4 : au moins 20 % ; V5 : relevé âgé d'au plus cinq minutes ; V8 : verrouillage à une borne confirmé ; V11 : anomalie ou deux usagers en 24 h ; V13 : contrôle atelier avant remise en circulation |
| Commandes | `actualiserTelemetrie()`, `signaler()`, `mettreHorsService()`, `controlerAAtelier()`, `changerBatterie()` ; démarrage et restitution internes au package via Usager |
| Événements produits | `VeloMisHorsService` (anomalie, deux signalements, supervision), `VeloRemisEnCirculation`, `BatterieChangee` ; un relevé ou un signalement qui ne change rien ne produit rien |
| Références | LocationId, BatterieId, UsagerId pour les signalements, TechnicienId pour la confirmation |
| Cycle de vie | Disponible ↔ en location ; hors service dès anomalie/panne ; retour après contrôle ; hors service peut coexister avec une location pas encore terminée |

La cohérence entre Usager et Vélo est locale et séquentielle (H9). Chaque
commande valide ses paramètres et construit le résultat avant les mutations.
Aucune transaction distribuée ni garantie entre deux instances concurrentes
du même identifiant n'est annoncée.

### Location et tarification

Location est une entité interne immuable d'Usager. Ses versions ont la même
identité LocationId ; l'appelant ne peut pas la terminer directement.
Elle conserve la formule de départ, les gratuités, les fermetures déjà reçues
et la fin éventuelle. Quand elle se termine, l'Usager publie `LocationTerminee`,
qui porte tout ce dont la facturation a besoin.

Le prix est calculé dans le contexte de facturation par le domain service
`CalculDuPrixDeLaCourse`, en centimes entiers. V10 limite à une gratuité de
quinze minutes ; V16 ajoute un crédit indépendant ; V12 supprime la part de
déverrouillage tout en conservant les avantages d'abonnement (H2). Le tarif
voté par la métropole est un paramètre, pas une série de constantes.

### Le schéma du modèle

Diagramme du modèle du core (pas de photo du dessin papier fournie) :
agrégats, contenu, identifiants qui les relient, événements, policies et
domain services.

```mermaid
classDiagram
    class Usager {
        UsagerId id
        Caution caution
        Formule formule
        louer()
        restituer()
        signalerPanne()
        regulariserImpayes()
    }
    class Velo {
        VeloId id
        BatterieId batterieId
        Telemetrie telemetrie
        LocationId locationEnCours
        estLouable()
        signaler()
        controlerAAtelier()
        changerBatterie()
    }
    class Location {
        LocationId id
        VeloId veloId
        UsagerId usagerId
        Formule formule
        Instant debut
        Instant fin
        montant(Tarif)
    }
    class Reservation {
        ReservationId id
        UsagerId usagerId
        VeloId veloId
        Instant expiration
        EtatReservation etat
        constaterExpiration()
        compteCommeExpiration()
    }
    Usager "1" *-- "0..1" Location : en cours
    Usager --> Caution
    Usager --> Formule
    Location --> VeloId : référence
    Location --> Tarif : calcul
    Velo --> LocationId : référence
    Velo --> BatterieId : batterie amovible
    Velo --> Telemetrie
    Telemetrie --> Position
    Telemetrie --> PourcentageBatterie
    Telemetrie --> BorneId
    Reservation --> UsagerId : référence
    Reservation --> VeloId : référence
    Reservation --> ReservationId
```

### Événements et policies

| Événement (au passé) | Policy déclenchée (« Quand…, alors… ») | État dans le code |
| --- | --- | --- |
| Débit refusé (`DebitRefuse`, produit par `CourseFacturee`) | Quand le débit d'une course échoue, alors bloquer le compte de l'usager jusqu'à régularisation (V17) | Policy `BlocageApresDebitRefuse` codée ; renvoie `CompteBloque` ; SC3, POL1 à POL3 |
| Vélo mis hors service (`VeloMisHorsService`) | Quand le vélo réservé passe hors service, alors annuler la réservation sans pénalité et prévenir l'usager (H1) | Policy `AnnulationReservationApresPanne` codée ; produit `ReservationAnnuleePourPanne` ; quatre vérifications H1 |
| Réservation annulée pour panne (`ReservationAnnuleePourPanne`) | Quand une réservation est annulée pour panne, alors prévenir l'usager par NotiFlash | Record codé ; envoi NotiFlash simulé |
| Vélo mis hors service (`VeloMisHorsService`) | Quand un vélo passe hors service, alors missionner un technicien (V11) | Événement codé ; mission à coder avec le planning (V14) |
| Location terminée (`LocationTerminee`) | Quand une location se termine, alors calculer la course et demander son débit à PaySûr (V9) | `CalculDuPrixDeLaCourse` et `CourseFacturee` codés ; débit simulé |
| Station fermée | Quand une station ferme, alors accorder 15 minutes aux usagers en location et les prévenir (V16) | `prevenirFermeture()` renvoie `CreditDeFermetureAccorde` ; notification simulée |
| Vélo remis en circulation (`VeloRemisEnCirculation`) | Quand le contrôle est concluant, alors le vélo redevient louable dès un relevé valide (V13, H3) | Codé dans `Velo.controlerAAtelier()` |
| Réservation expirée (`ReservationExpiree`) | Quand une troisième expiration arrive en 7 jours, alors interdire la réservation pendant 7 jours (V7) | Événement codé ; compteur et sanction à coder |

La policy **codée** est `BlocageApresDebitRefuse.quand(DebitRefuse, Usager)`.
Elle relie deux agrégats : l'événement `DebitRefuse` sort de `CourseFacturee`
(facturation), et la policy envoie la commande `bloquerPourImpaye()` à
l'Usager (core), qui renvoie `CompteBloque`. La policy ne vérifie aucune règle :
c'est l'Usager qui applique V17. SC3 passe par cette policy ; POL1 à POL3
couvrent le blocage, le mauvais destinataire et la répétition du refus. Le
déclenchement est synchrone et explicite, sans bus d'événements.

La policy `AnnulationReservationApresPanne.quand(VeloMisHorsService, Reservation)`
couvre H1 : elle reçoit l'événement du vélo et la réservation correspondante. La réservation
encore en cours devient ANNULEE_POUR_PANNE, reste rattachée au même VeloId
et produit `ReservationAnnuleePourPanne` pour l'usager concerné. Réexécuter
la policy ne produit pas une deuxième annulation. L'application doit appeler
cette policy lorsqu'elle constate le hors-service ; il n'y a pas de bus automatique.

Les quatre vérifications H1 couvrent l'anomalie Voltrak, les deux signalements,
le mauvais vélo et la panne après l'échéance. Une réservation ordinaire expire
à dix minutes exactement ; une annulation pour panne antérieure à l'échéance
reste exclue de `compteCommeExpiration()`, même après ce délai. La qualification
de l'expiration est codée ; le compteur glissant et la sanction complète V7
ne le sont pas encore. La commande de réservation n'est pas encore raccordée
à l'exclusivité du vélo ni au déverrouillage V6.

### Les domain services codés

| Le calcul (son nom) | Ce qu'il reçoit | Pourquoi il n'appartient à aucun objet |
| --- | --- | --- |
| `CalculDuPrixDeLaCourse.montant()` (facturation, section 8 du sujet « Tarifs en vigueur ») | Une `LocationTerminee` et le `Tarif` en vigueur ; renvoie un `Montant` | Le prix dépend de la location (formule, durée, minutes offertes, panne) et du tarif voté chaque année par la métropole : la location ne connaît pas le tarif, le tarif ne connaît aucune location |
| `VelosLouablesPour.calculer()` (core) | Un Usager, une collection de Velo candidats, un Instant ; renvoie une liste immuable de VeloId | Usager possède les droits V2/V3/V17, chaque Vélo possède son état physique V4/V5/V11 ; aucun agrégat ne possède les droits et tous les vélos candidats |

Les deux classes sont sans état et ne modifient rien. Le calcul du prix est
vérifié par V9 (course, abonnements, nouveau tarif), V10, V12, H2, H5 et H8 ;
la sélection par DS1 à DS3 et SC1. `louer()` revérifie toujours les invariants
au départ. Les domain services restent l'exception : toutes les autres règles
sont portées par les agrégats.

Le prototype expose le cycle de réservation utile à H1 ; il ne raccorde pas
encore la réservation à la location et n'expose pas de commande de redistribution.
Il ne constitue pas une application métier couvrant les dix-huit règles.

## 7. Les scénarios — code exact de SC1, SC2 et SC3

Chaque vérification ci-dessous est copiée telle quelle depuis
`src/main/java/fr/td/Verifications.java`. Les constantes et méthodes de
préparation (`DEBUT`, `LOCATION`, `TARIF`, `PRIX`, `velo()`, `releve()`,
`retour()`, `usager()`) sont définies dans ce même fichier. Les Instant sont en
UTC : 8 h 15 à Tours correspond à 7 h 15 UTC.

### SC1 — Cas nominal : le trajet d'Emma

Le 6 novembre 2026, Emma, abonnée mensuelle, déverrouille un vélo à la station
Gare à 8 h 15. À 8 h 38, la station Hôtel de Ville est pleine : elle le signale
et repart vers Halles, où elle verrouille son vélo à 8 h 47.

| Étape | Acteur / policy | Commande | Agrégat | Règles | Événement / résultat |
| --- | --- | --- | --- | --- | --- |
| 1 | Application | Proposer les vélos louables | VelosLouablesPour | V2 à V5 | Le vélo de Gare est proposé |
| 2 | Emma | Louer | Usager + Vélo | V2 à V5 | `LocationCommencee` |
| 3 | Emma | Signaler station pleine | Usager | V10 | `GratuiteStationPleineAccordee` (15 min) |
| 4 | Voltrak simulé | Restituer avec verrouillage à Halles | Usager + Vélo | V8 | `LocationTerminee`, vélo de nouveau louable |
| 5 | Facturation | Calculer le prix | CalculDuPrixDeLaCourse | V9, V10, H5 | 32 minutes, 45 offertes : 0 euro |

```java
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
```

Résultat : passe. Quand le prix est sorti de la Location vers la facturation,
`LocationTerminee` a dû porter les minutes offertes : sans elles, la gratuité
station pleine d'Emma aurait été perdue (H5).

### SC2 — Refus : le vélo 4417

Mardi 10 novembre 2026, un usager signale un frein qui frotte sur le vélo 4417
à 9 h, un autre le signale à 17 h. Un troisième essaie de le louer : refusé.
Mehdi le contrôle à l'atelier ; le lendemain, avec un relevé valide, il redevient louable.

| Étape | Acteur / policy | Commande | Agrégat | Règles | Événement / résultat |
| --- | --- | --- | --- | --- | --- |
| 1 | Premier usager | Signaler | Vélo | V11 | Signalement mémorisé, aucun événement |
| 2 | Deuxième usager | Signaler | Vélo | V11 | `VeloMisHorsService` (deux signalements) |
| 3 | Troisième usager | Louer | Usager + Vélo | V11 | Refusé (`LocationRefusee`), rien ne change |
| 4 | Mehdi | Contrôler à l'atelier | Vélo | V13 | `VeloRemisEnCirculation` |
| 5 | Voltrak simulé | Actualiser la télémétrie | Vélo | V4, V5 | Vélo de nouveau louable |

```java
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
```

Résultat : passe. L'affectation de la mission du technicien (V14) n'est pas simulée.

### SC3 — Cas qui passe par la policy : la caution de Malik

Le 6 novembre 2026, Malik part à 8 h 15. Pendant son trajet, PaySûr ne peut
pas renouveler sa caution (carte expirée). Il rend son vélo à 8 h 25 ; le
débit de 2,50 euros est refusé : son compte est bloqué. Il régularise le soir
et peut de nouveau louer.

| Étape | Acteur / policy | Commande | Agrégat | Règles | Événement / résultat |
| --- | --- | --- | --- | --- | --- |
| 1 | Malik | Louer | Usager + Vélo | V2 à V5 | `LocationCommencee` |
| 2 | PaySûr via l'ACL | Actualiser la caution (EXPIRED_CARD) | Usager | H4 | `CautionActualisee`, location maintenue |
| 3 | Voltrak simulé | Restituer | Usager + Vélo | V8, H4 | `LocationTerminee` |
| 4 | Facturation | Calculer le prix, ouvrir la course | CalculDuPrixDeLaCourse, CourseFacturee | V9 | 2,50 euros à débiter |
| 5 | PaySûr simulé | Enregistrer le débit refusé | CourseFacturee | V17 | `DebitRefuse` |
| 6 | Policy BlocageApresDebitRefuse | Bloquer pour impayé | Usager | V17 | `CompteBloque` ; nouveau départ refusé |
| 7 | Malik, PaySûr | Régulariser, renouveler la caution, louer | CourseFacturee, Usager | V2, V17 | `CourseReglee`, `ImpayesRegularises`, départ accepté |

```java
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
```

Résultat : passe. SC3 traverse l'ACL, l'agrégat principal, l'agrégat
CourseFacturee et la policy. Au J2, le test fabriquait lui-même `DebitRefuse` ;
il est maintenant produit par `CourseFacturee.enregistrerDebitRefuse()`.

## 8. L'évolution du modèle — J1, puis J2 et J3

### 8.1 Le modèle v1 (J1)

[modele-v1.md](modele-v1.md) conserve la première proposition, réalisée avec
le résumé avant l'ajout du dossier client. Son contenu est gardé tel quel.
Le diagramme courant se trouve en section 6.

### Les règles orphelines

Au J1, sans Usager ni planning, V3, V7, V14, V15 et V18 ne trouvaient aucun
objet. V3 et V17 ont trouvé leur place dans l'agrégat Usager. Restent
orphelines dans le code : exclusivité et déverrouillage V6, compteur et
sanction V7, V14 (planning et secteur), V15 (redistribution), V18 (perte après
24 h). V11 reste partielle pour l'affectation d'intervention et V17 pour les
réservations. Ces règles sont rattachées en section 6 aux agrégats Réservation,
Planning de technicien et Redistribution, sans fausse implémentation.

### Ce qui a coincé dans le code

La limite « un vélo en location par usager » ne peut pas être protégée par un
Vélo seul. Le premier modèle n'avait ni Usager, ni date de télémétrie, ni
borne, ni confirmation de cadenas. Une batterie simplement portée comme
pourcentage ignorait aussi son identité amovible.

### 8.2 Les constats (J2 et J3)

| Étape | Dans la v1… Après… on a… parce que… |
| --- | --- |
| 1 — J2 | Dans la v1, « disponible » avait un seul sens, porté par Vélo. Après l'Event Storming, on a distingué la louabilité de la supervision (borne, 20 %, télémétrie récente) de la disponibilité atelier (hors atelier), dans deux contextes qui partagent seulement `VeloId`, parce que le même mot change de sens d'un bounded context à l'autre et que chaque contexte a son propre modèle. |
| 2 — J2 | Dans la v1, la location en cours était rattachée au Vélo et V3, V17 étaient orphelines. Après l'Event Storming, on a placé la commande « Louer » sur l'agrégat Usager, qui contient sa Location, parce que l'objet qui peut dire non doit détenir toutes les informations de l'invariant : quota, caution et blocage. |
| 3 — J3 | Dans la v1, le débit refusé était un booléen posé sur l'usager et le prix était calculé par la Location elle-même. Après avoir codé l'agrégat principal et rejoué SC3, on a fait renvoyer un événement par chaque commande, créé l'agrégat `CourseFacturee` qui produit `DebitRefuse`, et sorti le prix dans le domain service `CalculDuPrixDeLaCourse`, parce qu'une policy doit recevoir un événement produit par un agrégat et envoyer une commande à un autre (c'est l'Usager qui décide V17), et que le prix dépend du tarif voté chaque année, que la location ne connaît pas. |

### 8.3 Autres constats de la révision après lecture du dossier client

| Dans la v1… Après lecture… on a… parce que… |
| --- |
| Une restitution était une date et une position. On exige maintenant une télémétrie verrouillée à une borne, parce que V8 est un fait physique confirmé par un système externe. |
| La batterie était un simple niveau. On a ajouté BatterieId et l'invalidation après échange, parce que l'identité de la batterie est indépendante de l'identité du cadre. |
| Les règles de prix étaient des constantes provisoires. On a introduit Montant et Tarif, parce que les value objects rendent les calculs explicites et que la métropole révise les tarifs chaque année. |
| La réservation n'avait qu'un délai. On a distingué une expiration d'une annulation pour panne, parce que seule l'expiration compte pour la sanction V7 (H1). |
| Au J2, Location et Disponibilité étaient deux contextes. En codant `louer()`, on les a regroupés dans le core `fr.td.location`, parce que la même commande vérifie dans le même instant les droits de l'usager (V2, V3, V17) et l'état du vélo (V4, V5, V11) : les séparer aurait coupé un invariant en deux. Le sens atelier du mot « Vélo » reste un modèle à part dans Exploitation. |

## 9. Hypothèses et questions ouvertes

Les quatre premiers points répondent exactement à la section 12 du dossier.
H5 et H6 sont deux hypothèses supplémentaires, distinctes de l'exemple fourni
sur le nombre de réservations simultanées. H7 à H9 explicitent d'autres limites.

| N° | Question / hypothèse retenue | Parce que… | Impact et vérification |
| --- | --- | --- | --- |
| H1 | Vélo réservé puis hors service : annuler sans report automatique et sans compter une expiration V7 ; prévenir l'usager | La panne relève du service, pas d'une absence de retrait ; choisir un autre vélo à sa place pourrait lui imposer une autre station | Policy AnnulationReservationApresPanne déclenchée par VeloMisHorsService, événement ReservationAnnuleePourPanne ; quatre vérifications H1 ; exclusivité V6, compteur V7 et envoi NotiFlash restent à intégrer |
| H2 | Panne non retrouvée : conserver le prix V12 des minutes, sans déverrouillage ni pénalité ; ne pas ajouter ce signalement V12 au seuil V11 | La panne a déjà déclenché le hors-service immédiat et un contrôle ; revenir sur le prix sans preuve pénaliserait l'usager | Location terminée pour panne, test H2 ; pas de procédure de contestation codée |
| H3 | Après échange de batterie, retenir un niveau inconnu pour chacun des vélos jusqu'à un relevé strictement postérieur à l'échange | Le niveau d'avant échange appartient à l'ancienne batterie ; la priorité 1 interdit un vélo potentiellement vide | BatterieId, date de changement et estLouable ; test H3 sur les deux vélos |
| H4 | Une caution expirant en route n'interrompt pas la location et n'empêche pas sa restitution ; un nouveau départ exige une caution valide | Bloquer la restitution aggraverait le risque et contredirait le cycle physique de V8 | Usager contrôle la caution au départ uniquement ; H4 et SC3 |
| H5 | Les 30 minutes abonné, les 15 minutes V10 et les crédits V16 s'additionnent ; jamais de montant négatif | Chaque règle donne un avantage distinct et V16 le distingue explicitement du droit V10 | CalculDuPrixDeLaCourse, H5 et SC1 |
| H6 | Horodater les relevés ; ignorer les messages anciens ou dupliqués et refuser un relevé futur pour louer | Le dernier message arrivé peut être plus ancien que le dernier état connu ; éviter de rétablir une batterie périmée | Velo.actualiserTelemetrie, H6 ; même horodatage = premier relevé retenu |
| H7 | Inclure exactement 24 h dans la fenêtre V11 ; créditer une seule fois une fermeture d'une même station par location | Les bornes doivent être déterministes ; une notification répétée ne constitue pas un nouveau préjudice | Tests H7 ; plusieurs épisodes de fermeture de la même station ne sont pas distingués |
| H8 | Toute minute commencée est facturée ; la panne supprime le déverrouillage, conserve les gratuités et ne produit pas de remboursement négatif | V9 ne définit pas l'arrondi et V12 limite le prix aux minutes ; un calcul explicite évite des doubles interprétations | CalculDuPrixDeLaCourse ; test H8 |
| H9 | Une instance de référence par identifiant et des commandes séquentielles ; la formule est celle du départ, le tarif est fourni au calcul | Le TD J1 demande le modèle sans infrastructure ; l'historisation des tarifs sera une décision d'application | Pas de persistance, d'accès concurrent ni de verrou distribué ; voir limites ci-dessous |

Questions ouvertes pour la suite :

- Comment versionner les tarifs annuels et figer celui applicable à une course ?
- Comment notifier et affecter une intervention de manière fiable après un hors-service ?
- Quel mécanisme transactionnel réservera Usager et Vélo en cas de déverrouillages simultanés ?
- Comment raccorder Reservation à l'exclusivité et au déverrouillage V6, puis au compteur et à la sanction V7 ?
- Comment déclencher V18, traiter l'échec d'encaissement et retrouver le vélo ?
- Comment appliquer l'âge minimum de 16 ans à l'inscription et gérer les périodes d'abonnement ?
- Quels mécanismes appliqueront l'anonymisation à 30 jours et le rapport trimestriel ?
- Comment sélectionner les secteurs d'intervention et optimiser les objectifs de redistribution ?

Ces questions délimitent le travail ultérieur ; les cas explicitement flous
de la section 12 ont tous une hypothèse choisie ci-dessus.

### Traçabilité des règles du dossier client

La colonne « état » décrit le prototype et ses vérifications, pas un système
complet en production. Les confirmations externes sont simulées.

| Règle | Objet et vérification | État et limites |
| --- | --- | --- |
| V1 | Formule, V1 | Trois formules codées ; validité et paiement des abonnements non gérés. |
| V2 | Caution, Usager, V2 et ACL1–ACL4 | Caution de 150 euros contrôlée au départ ; pré-autorisation réelle non intégrée. |
| V3 | Usager, Vélo, V3 | Quota et départ confirmés en mémoire ; concurrence et persistance non gérées. |
| V4 | Vélo, V4 | Seuil de 20 % sur la dernière télémétrie connue ; H3 couvre l'échange de batterie. |
| V5 | Vélo, V5 | Télémétrie âgée d'au plus cinq minutes ; H6 couvre les messages anciens. |
| V6 | Réservation, V6 et H1 | Délai, `ReservationExpiree` et annulation codés ; exclusivité et déverrouillage par le réservataire non raccordés. |
| V7 | Réservation, H1 | Expiration distinguée d'une annulation ; compteur sur sept jours et sanction non codés. |
| V8 | Usager, Vélo, V8 | Verrouillage à une borne confirmé par télémétrie simulée. |
| V9 | CalculDuPrixDeLaCourse, Tarif, V9 | Prix de la course et avantages abonnés codés ; tarif fourni au calcul. |
| V10 | Location, V10 | Quinze minutes une fois par location ; état de station pleine fourni par l'appelant. |
| V11 | Vélo, V11 | Anomalie et deux signalements distincts codés ; mission de technicien non affectée. |
| V12 | Usager, Vélo, Location, V12 et H2 | Fin sur place, mise hors service et calcul du montant codés. |
| V13 | Vélo, V13 | Contrôle concluant par un technicien requis ; intervention d'atelier simulée. |
| V14 | Planning proposé en section 6 | Quota et regroupement par secteur non codés. |
| V15 | Redistribution proposée en section 6 | Créneau, objectifs et exclusion des vélos transportés non codés. |
| V16 | Location, V16 et H7 | Crédit distinct codé ; notification et ciblage des usagers simulés. |
| V17 | Usager, CourseFacturee, BlocageApresDebitRefuse ; V17, FAC1–FAC2, POL1–POL3 | Débit refusé, blocage et régularisation codés ; blocage des réservations et paiement réel non intégrés. |
| V18 | Perte proposée en section 6 | Déclaration après 24 heures, encaissement et blocage non codés. |

### Vérification des attendus J1, J2 et J3

| Attendu | Livrable |
| --- | --- |
| J1 — Sections 1, 2, 8 et 9, au moins 15 termes, au moins 6 hypothèses | Glossaire de plus de 30 termes ; H1 à H9, dont les quatre points de la section 12 |
| J1 — Value objects, entité, règles vérifiées | Records validants, Usager, Vélo, Location, Réservation et CourseFacturee ; 68 vérifications dans Verifications.java, toutes réussies |
| J2 — Event Storming | Schéma reconstitué en section 4 ; photo réelle du mur non fournie |
| J2 — 3 à 6 contextes, grille de décision | Cinq contextes avec responsabilité, langage et acteurs ; grille C1–C6 en section 3 |
| J2 — Context map | Relations nommées, sens U/D et une phrase chacune en section 5 |
| J2 — Un package par contexte, un mot à deux modèles | `fr.td.location`, `fr.td.facturation`, `fr.td.exploitation`, `fr.td.integration` ; `fr.td.domaine` supprimé ; deux classes `Velo` (EXP1, EXP2) |
| J2 — Événements du core et ACL | `LocationCommencee`, `LocationTerminee`, `VeloMisHorsService` et sept autres records au passé ; ACL PaySûr avec ACL1 à ACL4 |
| J3 — Canvas de l'agrégat principal et autres agrégats | Usager en section 6 ; Vélo, Réservation, Planning, Redistribution |
| J3 — Domain service et policy codés | `CalculDuPrixDeLaCourse` (tarifs) et `VelosLouablesPour` (DS1–DS3) ; `BlocageApresDebitRefuse` (POL1–POL3) et `AnnulationReservationApresPanne` (H1) |
| J3 — Commandes qui renvoient leur événement, deux vérifications par invariant | Usager, Vélo, Réservation, CourseFacturee ; V2 à V17, FAC1, FAC2 |
| J3 — SC1, SC2, SC3 copiés du code, SC3 par la policy | Section 7, code identique à Verifications.java au 24 novembre 2026 |
| J3 — Trois constats « Dans la v1… Après… on a… parce que… » | Section 8.2 |
| Lien du code sur la page de garde | https://github.com/romain-ponton/td-d-part |
