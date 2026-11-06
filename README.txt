TD — VéloCité : modèle du domaine
================================

Version du 6 novembre 2026 fondée sur Consignes/Sujet_VeloCite.docx.
Java 17 ou plus ; aucune dépendance Java externe.

Ouvrir le projet
----------------
Dans IntelliJ : ouvrir le dossier contenant pom.xml, Consignes/, docs/
et verifier.ps1. Les sources actualisées sont dans src/ à cette racine.
Le sous-dossier td-depart/ contient la copie du squelette de départ.

Documents et livrables
---------------------
Consignes/Sujet_VeloCite.docx : dossier client et attendus du jour 1.
Consignes/TD_Consignes.docx : présentation générale.
Consignes/Modele_Dossier_de_modelisation (1).docx : dossier Word rempli
pour David Sun et Romain Ponton (9 sections, tableaux et schémas intégrés).

docs/Dossier_modelisation.md : les 9 sections, glossaire, hypothèses,
diagrammes, scénarios et correspondance de toutes les règles V1 à V18.
Les sections 1, 2, 8 et 9 correspondent au livrable J1 ; les autres
sections proposent la conception à revoir aux J2/J3.
docs/modele-v1.md : première version conservée, antérieure au dossier client.

Binôme : David Sun et Romain Ponton. Le lien de partage reste à renseigner.

Code
----
Toutes les classes sont dans fr.td.domaine, une classe par concept :
- Usager : caution valide, au plus une location, blocage pour impayé.
- Velo : cadre, batterie amovible, télémétrie, borne et hors-service.
- Location : entité immuable, restitution, gratuités et calcul du prix.
- Records : identifiants, PourcentageBatterie, Position, Montant,
  Caution, Telemetrie et Tarif.
- Formule : à la course, abonnement mensuel, abonnement annuel.

V2/V3 : caution de 150 euros et quota d'un vélo par USAGER.
V4/V5 : au moins 20 % et télémétrie datant d'au plus cinq minutes.
V8 : la fin exige une confirmation de cadenas verrouillé à une borne.
V9/V10/V16 : prix en centimes, gratuité unique de station pleine,
             crédits de fermeture indépendants, tarif fourni au calcul.
V11/V13 : anomalie ou deux usagers distincts en 24 h, contrôle atelier.
V12 : panne en trajet, fin sur place et facturation des minutes.
V17 : le débit refusé bloque les nouvelles locations jusqu'au règlement.

La borne, le déverrouillage, les réponses PaySûr et les relevés Voltrak
sont simulés par des valeurs. NotiFlash n'est pas appelé.
Le code fourni Verificateur.java est intact ; Verifications.java
signale les échecs au processus appelant après le bilan.

Périmètre du jour 1
------------------
Le minimum demandé est de 3 value objects validants, une entité et
3 règles métier dont une limite numérique, chacune vérifiée.
Cette version dépasse ce minimum ; elle ne code pas tout le futur produit.

Restent orphelines dans le code : V6/V7 (réservations), V14 (planning
des interventions), V15 (redistribution) et V18 (perte après 24 h).
L'affectation d'une mission V11 et la partie réservation de V17 restent
à concevoir. Les périodes/frais d'abonnement, l'inscription, les applications
mobile/web, la persistance et le RGPD en production ne sont pas développés.

Les 4 incertitudes obligatoires du sujet et 5 autres décisions sont
justifiées en section 9 (H1 à H9). H1 concerne la réservation non codée.
H2 à H8 sont vérifiées sur les fonctions correspondantes.
H9 suppose une instance de référence par identifiant et des commandes
séquentielles ; le prototype ne protège pas les accès concurrents.

Lancer les vérifications
-----------------------
IntelliJ : clic droit sur src/main/java/fr/td/Verifications.java,
puis Run 'Verifications.main()'.

PowerShell, avec JAVA_HOME configuré ou javac dans le PATH :

    powershell -NoProfile -ExecutionPolicy Bypass -File .\verifier.ps1

Ou en précisant le dossier du JDK :

    powershell -NoProfile -ExecutionPolicy Bypass -File .\verifier.ps1 -JdkPath "C:\chemin\vers\jdk"

Le script compile avec javac --release 17 -encoding UTF-8 dans target/classes
et lance fr.td.Verifications ; un échec provoque un code de sortie non nul.
Bypass ne vaut que pour le processus PowerShell lancé.
Aucun téléchargement ni installation de Maven n'est nécessaire.

Résultat : 42 / 42 vérifications réussies, y compris les limites 19/20 %,
5 minutes, 24 heures, les refus sans état partiel et trois scénarios :
le trajet d'Emma, le vélo 4417 et la caution de Malik.
Les instants sont fixes et les calculs temporels utilisent UTC.

Si Maven et ses plugins sont disponibles :

    mvn compile
    java -cp target/classes fr.td.Verifications

Maven n'est pas installé dans l'environnement utilisé ; la validation a été
faite avec un JDK local et la cible Java 17 du script verifier.ps1.
