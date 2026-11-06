# Dossier de modélisation — VéloCité

Version 2 du 6 novembre 2026, après lecture de `Consignes/Sujet_VeloCite.docx`.
Sujet : VéloCité. Binôme : David Sun et Romain Ponton. Lien de partage du code : à renseigner.

Source métier : le dossier client VéloCité, sections 1 à 12. Les règles V1 à
V18 priment sur les entretiens. Les attendus du jour 1 sont en partie 2 :
sections 1, 2, 8 et 9 remplies, au moins 15 termes, 6 hypothèses, 3 value
objects, une entité et 3 règles vérifiées dont une limite numérique.

Cette version réalise ces attendus techniques et documentaires ; le lien de partage
du dossier reste à renseigner. Les sections 3 à 7
sont des propositions pour les J2/J3. Elles ne prétendent pas rendre compte
d'ateliers qui n'ont pas eu lieu. Les systèmes externes sont simulés par des valeurs.

## 1. Le domaine — J1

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
| PaySûr | Pré-autorisation, renouvellement de caution et résultat de débit | `Caution`, `Montant`, booléen d'acceptation |
| NotiFlash | Notifications mobiles et SMS | Réception de fermeture simulée ; aucun envoi réel |

Priorités : ne jamais proposer un mauvais vélo ; rendre les tarifs et règles
évolutifs ; assurer des vélos là où les usagers en ont besoin. Les boîtiers,
les plateformes externes, la comptabilité complète et la gestion du personnel
ne sont pas développés.

## 2. Le glossaire — J1, regroupement proposé pour J3

Les termes métier proviennent des entretiens, règles et précisions du dossier
client. Les identifiants et paramètres typés explicitent leur représentation Java.

| Contexte | Terme / Java | Définition métier | Exemple concret | Mots à éviter | Règles / source |
| --- | --- | --- | --- | --- | --- |
| Location | Usager / `Usager`, `UsagerId` | Personne inscrite pouvant utiliser le service | Emma | client, cycliste | V2, V3, V17 ; entretien Nathalie |
| Location | Location / `Location`, `LocationId` | Utilisation entre déverrouillage et fin confirmée ou panne | Emma, 8 h 15–8 h 47 | course facturée, réservation | V3, V8, V12 |
| Location | Formule / `Formule` | Choix entre course, abonnement mensuel et annuel | Abonnement mensuel | catégorie libre | V1 |
| Location | Abonné | Usager disposant d'un abonnement mensuel ou annuel | Emma | tout usager | V1, V9 |
| Location | Réservation | Droit temporaire d'un usager sur un vélo pendant dix minutes | Vélo Gare avant départ | location, blocage de compte | V6 |
| Location | Réservation expirée | Réservation non suivie d'un déverrouillage dans son délai | Non-retrait après dix minutes | annulation pour panne | V7 ; précisions |
| Disponibilité | Vélo / `Velo`, `VeloId` | Vélo identifié par son numéro de cadre, qui reste le même lors d'un échange de batterie | Cadre 4417 | batterie, boîtier | Précisions Vélo |
| Disponibilité | Batterie / `BatterieId` | Batterie amovible ayant son propre numéro | BAT-4417 déplacée sur 5120 | numéro de cadre | Précisions Vélo ; H3 |
| Disponibilité | Niveau de batterie / `PourcentageBatterie` | Charge issue de la dernière télémétrie, en pourcentage | 20 % | autonomie estimée | V4 |
| Disponibilité | Disponible en supervision / `estLouable()` | Vélo à une borne, chargé, connu récemment, non loué et non hors service ; les réservations seront aussi à intégrer | Gare, 80 %, relevé récent | disponible atelier | V3 à V6, V11 |
| Exploitation | Disponible atelier | Vélo qui n'est pas à l'atelier, quel que soit son niveau de batterie | Vélo à 10 % hors atelier | louable | Entretien Mehdi |
| Disponibilité | Télémétrie / `Telemetrie` | Relevé Voltrak de position, charge, cadenas et anomalie éventuelle | Message du boîtier à 8 h 14 | état saisi à la main | V4, V5, V8, V11 |
| Disponibilité | Position / `Position` | Coordonnées transmises par le boîtier | Latitude et longitude à Tours | borne, station | Précisions Télémétrie |
| Disponibilité | Cadenas | Verrou dont l'état est confirmé par le boîtier | Verrouillé à HALLES-01 | confirmation utilisateur seule | V8 |
| Disponibilité | Station / `StationId` | Emplacement regroupant 8 à 25 bornes | Gare, Halles | borne, position | Précisions Station |
| Disponibilité | Borne / `BorneId` | Point qui accueille, verrouille et recharge un vélo | GARE-01 | station entière | V3, V8 |
| Disponibilité | Station pleine | Station sans borne libre au moment du signalement | Hôtel de Ville à 8 h 38 | station fermée | V10 |
| Disponibilité | Station fermée | Station retirée du service par VéloCité | Halles en travaux | station pleine | V16 |
| Exploitation | Hors service / `EtatVelo.HORS_SERVICE` | Vélo interdit à la location jusqu'au contrôle atelier | Cadre 4417 signalé | batterie faible seule | V11, V13 |
| Exploitation | Signalement / `signaler()` | Déclaration d'anomalie par un usager identifié | Frein qui frotte | code Voltrak | V11 |
| Exploitation | Panne en trajet / `signalerPanne()` | Panne signalée pendant une location, qui la termine sur place | Frein inutilisable en route | restitution à une borne | V12 |
| Exploitation | Intervention | Mission attribuée à un technicien sur un secteur et une journée | Changement de plaquettes | course facturée | V11, V14 |
| Exploitation | Technicien / `TechnicienId` | Professionnel qui intervient et confirme le contrôle atelier | Mehdi | usager | V13, V14 |
| Exploitation | Contrôle atelier / `controlerAAtelier()` | Contrôle obligatoire avant retour en circulation | Freins vérifiés | recharge automatique | V13 |
| Exploitation | Course de redistribution | Aller-retour de camionnette entre stations à rééquilibrer | Périphérie vers centre | location, ligne facturée | Entretien Julien ; V15 |
| Exploitation | Objectif de remplissage | Nombre cible de vélos fixé pour une station | Objectif de Gare le matin | capacité totale | V15 |
| Paiement | Caution / `Caution` | Pré-autorisation de 150 euros, sans débit tant que le vélo n'est pas perdu | Caution de Malik | paiement de la course | V2, V18 |
| Paiement | Course facturée | Ligne facturée de déverrouillage et minutes payantes | 14 min = 3,10 euros | course de redistribution | Entretien Olivier ; V9 |
| Paiement | Montant / `Montant` | Valeur en centimes d'euro utilisée dans les calculs | 15000 centimes | nombre flottant d'euros | V2, V9 ; format PaySûr |
| Paiement | Tarif / `Tarif` | Paramètres du calcul de la course | 100 centimes + 15 par minute | constante dispersée | V9 ; priorité 2 |
| Paiement | Gratuité station pleine | Quinze minutes offertes au plus une fois par location | Emma à Hôtel de Ville | arrêt du compteur | V10 |
| Paiement | Crédit de fermeture | Quinze minutes distinctes du droit station pleine | Halles fermée | utilisation du droit V10 | V16 |
| Paiement | Compte bloqué / `estBloquePourImpaye()` | Compte ne pouvant plus louer ou réserver jusqu'au règlement | Débit refusé par PaySûr | vélo hors service | V17 |

Entités : Usager, Vélo et Location (identités stables malgré leurs évolutions).
La batterie a également une identité métier ; ce prototype n'en code que la
référence `BatterieId`, sans son cycle complet de maintenance.
Value objects : identifiants, Position, PourcentageBatterie, Montant, Caution,
Tarif et Telemetrie. Ils comparent leurs valeurs et valident leur construction.

## 3. Les sous-domaines — proposition J2

| Sous-domaine | Type | Justification |
| --- | --- | --- |
| Disponibilité et location | Core | Éviter les vélos vides, introuvables ou en panne répond à la première priorité. |
| Redistribution | Core | La disponibilité par station au matin différencie le service (priorité 3). |
| Maintenance | Supporting | Indispensable à la disponibilité ; cycle propre d'interventions et de contrôle. |
| Offre et tarification | Supporting | Tarifs municipaux annuels et formules évolutives, priorité 2. |
| Télémétrie et commande connectée | Supporting | Traduit les échanges Voltrak au profit du cœur sans développer la plateforme. |
| Paiement et notifications | Generic | Contrats externes imposés, à intégrer et traduire. |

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

## 4. Les bounded contexts — proposition J3

Le code du jour 1 reste dans `fr.td.domaine`, comme demandé.

| Canvas | Location | Disponibilité | Exploitation | Offre et facturation | Intégrations |
| --- | --- | --- | --- | --- | --- |
| Raison d'être | Protéger les droits et le cycle d'usage | Déterminer les vélos réellement louables | Intervenir et rééquilibrer les stations | Calculer les courses et gérer les impayés | Traduire Voltrak, PaySûr et NotiFlash |
| Classification | Core | Core | Core pour redistribution, supporting pour atelier | Supporting | Generic / supporting selon échange |
| Langage | Usager, location, réservation, expiration, restitution | Vélo, borne, télémétrie, batterie, cadenas | Signalement, intervention, technicien, contrôle, course de redistribution | Formule, tarif, course facturée, caution, gratuité | Relevé, anomalie, autorisation, débit, notification |
| Décisions | V2, V3, V6, V7, V8, V18 | V4, V5 et restrictions V6/V11/V15 | V11 à V15 | V1, V9, V10, V16, V17 | Traduction des contrats externes |
| Reçoit | Éligibilité du compte, disponibilité, confirmation de verrouillage | Relevés normalisés, mise hors service, contrôle, redistribution | Signalements et indisponibilités, état des stations | Locations terminées, stations pleines et fermées, résultats de débit | Messages partenaires et demandes de déverrouillage/paiement/notification |
| Émet | Location commencée/terminée, réservation expirée, vélo perdu | Disponibilité et confirmation physique du cycle | Ordres de mise hors service, remise en circulation, redistribution | Montant de course, état financier du compte, demande de débit | Relevés traduits, résultats financiers, confirmations et accusés |
| Questions | Transactions V3/V6 et délai V18 | Retards de messages et échanges de batterie | Affectation par secteur et objectifs | Version de tarif applicable, réclamations | Idempotence et erreurs partenaires |

## 5. La context map — proposition J2/J3

Toutes les flèches vont de l'amont U vers l'aval D. Les échanges en retour
sont des contrats distincts. Les intégrations traduisent les formats externes.

```mermaid
flowchart LR
    Voltrak["Voltrak externe"] -->|"U → D · ACL · relevés et confirmations"| Integrations["Intégrations"]
    PaySur["PaySûr externe"] -->|"U → D · ACL · résultats financiers"| Integrations
    NotiFlash["NotiFlash externe"] -->|"U → D · Conformist · accusés"| Integrations
    Integrations -->|"U → D · Customer/Supplier · télémétrie"| Disponibilite["Disponibilité"]
    Integrations -->|"U → D · Customer/Supplier · réponses de paiement"| Facturation["Offre et facturation"]
    Disponibilite -->|"U → D · Customer/Supplier · vélo louable et verrouillage"| Location["Location"]
    Location -->|"U → D · Customer/Supplier · occupations et fins"| Disponibilite
    Facturation -->|"U → D · Customer/Supplier · caution et blocage"| Location
    Location -->|"U → D · Customer/Supplier · location terminée"| Facturation
    Disponibilite -->|"U → D · Customer/Supplier · indisponibilités"| Exploitation["Exploitation"]
    Exploitation -->|"U → D · Customer/Supplier · contrôle et redistribution"| Disponibilite
    Exploitation -->|"U → D · Customer/Supplier · station fermée"| Facturation
    Location -->|"U → D · Customer/Supplier · demande de déverrouillage"| Integrations
    Facturation -->|"U → D · Customer/Supplier · demande de débit"| Integrations
    Exploitation -->|"U → D · Customer/Supplier · notifications"| Integrations
```

| Relation | Pourquoi |
| --- | --- |
| Voltrak → Intégrations, ACL | Les codes E-07/E-12 et le protocole restent hors du domaine ; le modèle reçoit une anomalie traduite. |
| PaySûr → Intégrations, ACL | AUTHORIZED et les codes d'erreur deviennent une caution ou un résultat de débit typé. |
| NotiFlash → Intégrations, Conformist | Le protocole d'accusé est imposé, sans concept métier à faire entrer dans le cœur. |
| Intégrations → Disponibilité / Facturation, Customer/Supplier | Les contextes demandent des données normalisées, sans jargon partenaire. |
| Disponibilité ↔ Location, Customer/Supplier dans chaque sens | Location utilise l'état physique ; Disponibilité consomme occupation et fin de location. |
| Facturation ↔ Location, Customer/Supplier dans chaque sens | Location exige une caution valide et un compte autorisé ; Facturation consomme la durée terminée. |
| Disponibilité ↔ Exploitation, Customer/Supplier dans chaque sens | Exploitation reçoit les indisponibilités et fournit les confirmations d'intervention. |
| Exploitation → Facturation, Customer/Supplier | Une fermeture ouvre un crédit distinct de V10. |
| Location / Facturation / Exploitation → Intégrations, Customer/Supplier | Ces contextes expriment les demandes ; les adaptateurs traduisent les appels aux partenaires. |

Les interfaces mobile/web (C1), la protection des données (C3), l'équipe et le
calendrier (C4) sont des contraintes du futur produit ; le livrable actuel est
le modèle Java du TD, sans connexion partenaire ni stockage de géolocalisation.

## 6. Le modèle du cœur — code J1 et proposition J3

### Canvas Usager

| Rubrique | Modèle actuel |
| --- | --- |
| Racine | `Usager`, égalité sur `UsagerId` |
| Dedans | Caution, formule et au plus une Location en cours, blocage pour impayé |
| Invariants | V2 : caution valide à 150 euros ; V3 : une location au plus ; V17 : aucun nouveau départ si bloqué |
| Commandes | `louer()`, `restituer()`, `signalerPanne()`, `signalerStationPleine()`, `prevenirFermeture()`, `actualiserCaution()`, `enregistrerResultatDebit()`, `regulariserImpayes()` |
| Résultats métier | Location commencée, Location terminée, Compte bloqué, Impayés régularisés |
| Références | Location connaît VeloId, sans conserver d'objet Vélo ; commandes coordonnées avec le vélo passé en paramètre |
| Cycle de vie | Autorisé → bloqué pour impayé → régularisé ; aucune location → location en cours → aucune location |

### Canvas Vélo

| Rubrique | Modèle actuel |
| --- | --- |
| Racine | `Velo`, identité sur le numéro de cadre VeloId |
| Dedans | Dernière Telemetrie, BatterieId, signalements par usager, indicateur hors service, référence LocationId |
| Invariants | V4 : au moins 20 % ; V5 : relevé âgé d'au plus cinq minutes ; V8 : verrouillage à une borne confirmé ; V11 : anomalie ou deux usagers en 24 h ; V13 : contrôle atelier avant remise en circulation |
| Commandes | `actualiserTelemetrie()`, `signaler()`, `mettreHorsService()`, `controlerAAtelier()`, `changerBatterie()` ; démarrage et restitution internes au package via Usager |
| Résultats métier | Télémétrie actualisée, Vélo mis hors service, Vélo contrôlé à l'atelier |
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
et la fin éventuelle. `montant(Tarif)` ne s'applique qu'à une location terminée.

V9 est calculée en centimes entiers. V10 limite à une gratuité de quinze
minutes. V16 ajoute un crédit indépendant. V12 termine sur place et supprime
la part de déverrouillage, tout en conservant les avantages d'abonnement (H2).
Le tarif est un paramètre, pas une série de constantes dans le calcul.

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
```

| Événement proposé | Policy « Quand…, alors… » | État dans le prototype |
| --- | --- | --- |
| Anomalie détectée | Quand Voltrak signale une anomalie, alors mettre le vélo hors service et demander une intervention | Hors service codé ; affectation d'intervention à venir |
| Vélo mis hors service après réservation | Quand le vélo réservé tombe en panne, alors annuler la réservation sans pénalité | H1 : décision de modèle, réservation non codée |
| Location terminée | Quand une location se termine, alors calculer la course et demander son débit | Calcul codé ; PaySûr simulé |
| Débit refusé | Quand le débit échoue, alors bloquer le compte jusqu'à régularisation | Blocage des locations codé ; réservation à venir |
| Station fermée | Quand la fermeture est reçue pour un usager en location, alors ajouter quinze minutes et le prévenir | Crédit codé ; notification simulée |
| Contrôle atelier confirmé | Quand le contrôle est concluant, alors lever le hors-service ; attendre une télémétrie après un échange de batterie | V13/H3 codés |

Les événements sont des résultats métier nommés au passé ; le TD J1 ne
contient pas de bus d'événements ni de policies asynchrones.

### Traçabilité de toutes les règles

| Règle | Objet responsable | État du code |
| --- | --- | --- |
| V1 | Formule | Trois formules, abonnements sans restriction de station ; facturation des abonnements hors prototype |
| V2 | Caution / Usager | Pré-autorisation de 150 euros et validité avant départ ; inscription/renouvellement simulés |
| V3 | Usager et Vélo | Quota par usager, exclusivité du vélo, borne et déverrouillage confirmé |
| V4 | Vélo / Telemetrie | Seuil inclus de 20 % sur le dernier relevé |
| V5 | Vélo / Telemetrie | Cinq minutes incluses ; au-delà, refus |
| V6 | Réservation / Usager / Vélo, à ajouter | Règle orpheline dans le code ; modèle d'expiration à concevoir |
| V7 | Usager et historique d'expirations, à ajouter | Règle orpheline dans le code |
| V8 | Usager / Vélo / Location | Fin uniquement après verrouillage confirmé à une borne |
| V9 | Location / Tarif / Formule | Prix de course et avantages abonnés |
| V10 | Location | Une seule gratuité par location ; état de station fourni comme valeur |
| V11 | Vélo puis Intervention, à ajouter | Détection et hors service codés ; mission d'un technicien à concevoir |
| V12 | Usager / Location / Vélo | Fin sur place, minutes facturées, hors service immédiat |
| V13 | Vélo | Contrôle concluant par technicien requis |
| V14 | Planning de technicien / Secteur, à ajouter | Règle orpheline dans le code |
| V15 | Redistribution / Station / Course de redistribution, à ajouter | Règle orpheline dans le code ; les vélos transportés ne sont pas modélisés |
| V16 | Location et notifications | Crédit indépendant de V10 codé ; réception/envoi simulés |
| V17 | Usager | Blocage des locations et régularisation codés ; réservation non implémentée |
| V18 | Location / Caution / Usager et policy temporelle, à ajouter | Règle orpheline dans le code |

Le prototype n'expose aucune réservation ni commande de redistribution.
Il ne constitue pas une application métier couvrant les dix-huit règles ;
il dépasse le minimum de trois règles vérifiées demandé au jour 1.

## 7. Les scénarios — exécutés dans Verifications

### SC1 — Cas nominal : le trajet d'Emma

Le 6 novembre 2026, Emma, abonnée mensuelle, déverrouille à Gare à 8 h 15,
signale Hôtel de Ville pleine à 8 h 38 et verrouille à Halles à 8 h 47.
Les Instant utilisent UTC : 8 h 15 à Tours correspond ici à 7 h 15 UTC.

| Étape | Acteur / policy | Commande | Agrégat / contexte | Règles | Résultat |
| --- | --- | --- | --- | --- | --- |
| 1 | Emma, confirmation Voltrak simulée | Louer | Usager + Vélo / Location, Disponibilité | V2 à V5 | Location commencée |
| 2 | Emma, station pleine confirmée | Signaler station pleine | Location / Location | V10 | Quinze minutes ajoutées |
| 3 | Voltrak simulé | Restituer avec relevé verrouillé à Halles | Usager + Vélo | V8 | Location terminée, vélo libéré |
| 4 | Calcul métier | Calculer le montant | Location / Offre | V9, V10, H5 | 32 minutes, 45 gratuites : 0 euro |

Résultat : passe, vérification SC1. L'hypothèse H5 explicite le cumul des gratuités.

### SC2 — Refus : le vélo 4417

Le 10 novembre 2026, un usager signale le cadre 4417 à 9 h et un autre
à 17 h. Un troisième tente de le louer. Mehdi confirme ensuite son contrôle à l'atelier.

| Étape | Acteur / policy | Commande | Agrégat / contexte | Règles | Résultat |
| --- | --- | --- | --- | --- | --- |
| 1 | Premier usager | Signaler | Vélo / Disponibilité | V11 | Premier signalement mémorisé |
| 2 | Deuxième usager | Signaler | Vélo / Disponibilité | V11 | Vélo hors service |
| 3 | Troisième usager | Louer | Usager + Vélo | V11 | Location refusée, aucun état partiel |
| 4 | Mehdi | Confirmer le contrôle atelier | Vélo / Exploitation | V13 | Hors-service levé |
| 5 | Voltrak simulé | Actualiser avec relevé récent | Vélo / Disponibilité | V4, V5 | Vélo de nouveau louable |

Résultat : passe, SC2 utilise le 10 novembre à 9 h et 17 h, puis le lendemain
à 9 h à Tours ; l'affectation de la mission V14 n'est pas simulée.

### SC3 — Plusieurs contextes : la caution de Malik

Le 6 novembre 2026, Malik part à 8 h 15 avec une caution valide. Le renouvellement
échoue pendant sa course. Il restitue à 8 h 25. Le débit de 2,50 euros
échoue, puis Malik régularise et obtient une nouvelle caution valide.

| Étape | Acteur / policy | Commande | Agrégat / contexte | Règles | Résultat |
| --- | --- | --- | --- | --- | --- |
| 1 | Malik / Voltrak simulé | Louer | Usager + Vélo | V2 à V5 | Location commencée |
| 2 | PaySûr simulé | Actualiser la caution refusée | Usager / Paiement | H4 | Location maintenue |
| 3 | Voltrak simulé | Restituer | Usager + Vélo | V8, H4 | Location terminée normalement |
| 4 | Calcul puis PaySûr simulé | Calculer et enregistrer un débit refusé | Location puis Usager | V9, V17 | 2,50 euros, compte bloqué |
| 5 | PaySûr simulé | Régulariser et renouveler la caution | Usager | V2, V17 | Compte autorisé, nouveau départ possible |

Résultat : passe, SC3. Les refus de nouveau départ avant régularisation
et avec caution expirée sont également couverts séparément par V17 et H4.

## 8. L'évolution du modèle — J1, puis J2/J3

### 8.1 Modèle v1 conservé et version actuelle

[modele-v1.md](modele-v1.md) conserve la première proposition, réalisée avec
le résumé avant l'ajout du dossier client. Son contenu est gardé tel quel.
Le diagramme courant se trouve en section 6.

Ce qui a coincé dans le code : la limite « un vélo en location par usager »
ne peut pas être protégée par un Vélo seul. Le premier modèle n'avait ni
Usager, ni date de télémétrie, ni borne, ni confirmation de cadenas. Une
batterie simplement portée comme pourcentage ignorait aussi son identité amovible.

Règles orphelines actuelles : V6/V7 (réservations), V14 (planning et secteur),
V15 (redistribution), V18 (perte après 24 h). V11 reste partielle pour
l'affectation d'intervention et V17 pour les réservations. Ces règles sont
rattachées à des concepts proposés en section 6, sans fausse implémentation.

### 8.2 Constats de la révision après lecture client

Ces constats décrivent la révision réelle de cette version, pas des ateliers J2/J3.

| Dans la v1… Après lecture… on a… parce que… |
| --- |
| Vélo portait la seule location en cours. On a ajouté Usager comme racine avec sa Location, parce que l'invariant V3 doit être protégé au niveau qui connaît toutes les locations de cet usager. |
| Disponible signifiait seulement non loué et non en maintenance. On a distingué état local et louabilité calculée, parce que le langage de la supervision impose batterie, borne et fraîcheur, contrairement au langage de l'atelier. |
| Une restitution était une date et une position. On exige maintenant une télémétrie verrouillée à une borne, parce que V8 est un fait physique confirmé par un système externe. |
| La batterie était un simple niveau. On a ajouté BatterieId et l'invalidation après échange, parce que l'identité de la batterie est indépendante de l'identité du cadre. |
| La caution était un booléen et les règles étaient provisoires. On a introduit Caution, Montant et Tarif, parce que les value objects rendent explicites montant, expiration et calculs tout en isolant PaySûr. |

Les constats à ajouter après les ateliers J2/J3 porteront sur les transactions
entre agrégats, le placement des réservations et les frontières de contexte.

## 9. Hypothèses et questions ouvertes

Les quatre premiers points répondent exactement à la section 12 du dossier.
H5 et H6 sont deux hypothèses supplémentaires, distinctes de l'exemple fourni
sur le nombre de réservations simultanées. H7 à H9 explicitent d'autres limites.

| N° | Question / hypothèse retenue | Parce que… | Impact et vérification |
| --- | --- | --- | --- |
| H1 | Vélo réservé puis hors service : annuler sans report automatique et sans compter une expiration V7 ; prévenir l'usager | La panne relève du service, pas d'une absence de retrait ; choisir un autre vélo à sa place pourrait lui imposer une autre station | Policy de réservation proposée ; V6/V7 restent orphelines dans le code |
| H2 | Panne non retrouvée : conserver le prix V12 des minutes, sans déverrouillage ni pénalité ; ne pas ajouter ce signalement V12 au seuil V11 | La panne a déjà déclenché le hors-service immédiat et un contrôle ; revenir sur le prix sans preuve pénaliserait l'usager | Location terminée pour panne, test H2 ; pas de procédure de contestation codée |
| H3 | Après échange de batterie, retenir un niveau inconnu pour chacun des vélos jusqu'à un relevé strictement postérieur à l'échange | Le niveau d'avant échange appartient à l'ancienne batterie ; la priorité 1 interdit un vélo potentiellement vide | BatterieId, date de changement et estLouable ; test H3 sur les deux vélos |
| H4 | Une caution expirant en route n'interrompt pas la location et n'empêche pas sa restitution ; un nouveau départ exige une caution valide | Bloquer la restitution aggraverait le risque et contredirait le cycle physique de V8 | Usager contrôle la caution au départ uniquement ; H4 et SC3 |
| H5 | Les 30 minutes abonné, les 15 minutes V10 et les crédits V16 s'additionnent ; jamais de montant négatif | Chaque règle donne un avantage distinct et V16 le distingue explicitement du droit V10 | Location.montant, H5 et SC1 |
| H6 | Horodater les relevés ; ignorer les messages anciens ou dupliqués et refuser un relevé futur pour louer | Le dernier message arrivé peut être plus ancien que le dernier état connu ; éviter de rétablir une batterie périmée | Velo.actualiserTelemetrie, H6 ; même horodatage = premier relevé retenu |
| H7 | Inclure exactement 24 h dans la fenêtre V11 ; créditer une seule fois une fermeture d'une même station par location | Les bornes doivent être déterministes ; une notification répétée ne constitue pas un nouveau préjudice | Tests H7 ; plusieurs épisodes de fermeture de la même station ne sont pas distingués |
| H8 | Toute minute commencée est facturée ; la panne supprime le déverrouillage, conserve les gratuités et ne produit pas de remboursement négatif | V9 ne définit pas l'arrondi et V12 limite le prix aux minutes ; un calcul explicite évite des doubles interprétations | Location.montant ; test H8 |
| H9 | Une instance de référence par identifiant et des commandes séquentielles ; la formule est celle du départ, le tarif est fourni au calcul | Le TD J1 demande le modèle sans infrastructure ; l'historisation des tarifs sera une décision d'application | Pas de persistance, d'accès concurrent ni de verrou distribué ; voir limites ci-dessous |

Questions ouvertes pour la suite :

- Comment versionner les tarifs annuels et figer celui applicable à une course ?
- Comment notifier et affecter une intervention de manière fiable après un hors-service ?
- Quel mécanisme transactionnel réservera Usager et Vélo en cas de déverrouillages simultanés ?
- Quel modèle de réservation portera V6/V7 et annulera selon H1 ?
- Comment déclencher V18, traiter l'échec d'encaissement et retrouver le vélo ?
- Comment appliquer l'âge minimum de 16 ans à l'inscription et gérer les périodes d'abonnement ?
- Quels mécanismes appliqueront l'anonymisation à 30 jours et le rapport trimestriel ?
- Comment sélectionner les secteurs d'intervention et optimiser les objectifs de redistribution ?

Ces questions délimitent le travail ultérieur ; les cas explicitement flous
de la section 12 ont tous une hypothèse choisie ci-dessus.

### Vérification des attendus J1

| Attendu | Livrable |
| --- | --- |
| Sections 1, 2, 8, 9 remplies | Présent dossier |
| Au moins 15 termes du dossier client | Glossaire avec plus de 30 termes et distinction des homonymes |
| Au moins 6 hypothèses, dont les quatre obligatoires | H1 à H9, origine, justification, impact et couverture indiqués |
| Premier diagramme avec entités, value objects et règles orphelines | V1 préservée et diagramme courant en section 6 |
| Au moins 3 records validants | Identifiants, Position, PourcentageBatterie, Montant, Caution, Tarif, Telemetrie |
| Au moins une entité, égalité par identifiant | Usager, Vélo et Location |
| Au moins 3 règles dont une limite numérique | V2, V3, V4, V5, V8, V9, V10, V12, V13 ; V11, V16 et V17 avec intégrations partielles détaillées |
| Une vérification par règle codée, acceptation et refus | 42 vérifications déterministes dans Verifications.java |
| Outil de vérification fourni intact | Verificateur.java restauré ; propagation d'échec gérée par Verifications |
| Code et dossier accessibles au binôme | David Sun et Romain Ponton ; fichiers locaux prêts, lien de partage à renseigner |
