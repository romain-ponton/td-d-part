# VéloCité — Modèle du domaine

Projet de Romain Ponton, Raphaël Portailler et David Sun, fondé sur le dossier client VéloCité et
le nouveau modèle de dossier de modélisation.

**Java 17 minimum, sans dépendance Java externe.** Le programme
`fr.td.Verifications` exécute les règles et les scénarios : **68 vérifications**.

## Démarrage rapide sous Windows

Ouvrir un terminal PowerShell dans le dossier qui contient `pom.xml`. Par exemple,
après avoir adapté le chemin à votre installation :

```powershell
Set-Location -LiteralPath 'C:\Dev\Domain Driven Design\td-depart'
```

Avec `JAVA_HOME` configuré ou `javac` dans le `PATH`, compiler et lancer tous
les contrôles en une commande :

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\verifier.ps1
```

Si Java n'est pas dans le `PATH`, préciser le dossier du JDK. Exemple avec le
JDK présent sur la machine utilisée pour vérifier ce projet :

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\verifier.ps1 -JdkPath 'C:\Program Files\Eclipse Adoptium\jdk-25.0.5.8-hotspot'
```

Adapter ce chemin à l'installation locale. Le script compile avec
`javac --release 17`, écrit dans `target/classes`, puis lance les vérifications.
Il renvoie un échec si la compilation ou un contrôle échoue. Le paramètre
`Bypass` s'applique au seul processus PowerShell lancé.

## Configurer et vérifier les outils

Un **JDK** complet est nécessaire : il fournit `java`, `javac` et `jar`.
Pour configurer le terminal courant avec le JDK local :

```powershell
$env:JAVA_HOME = 'C:\Program Files\Eclipse Adoptium\jdk-25.0.5.8-hotspot'
$env:Path = (Join-Path $env:JAVA_HOME 'bin') + ';' + $env:Path
java -version
javac -version
jar --version
```

Ces variables ne modifient pas la configuration permanente de Windows.
Maven est facultatif. Python 3 n'est nécessaire que pour régénérer le dossier Word.

## Compiler uniquement, sans Maven

Les commandes suivantes supposent que `javac` et `java` sont disponibles dans
le `PATH` et que le terminal est à la racine du projet :

```powershell
New-Item -ItemType Directory -Force -Path .\target\classes | Out-Null
$sources = @(Get-ChildItem -Recurse -File -LiteralPath .\src\main\java -Filter '*.java' | ForEach-Object { $_.FullName })
javac --release 17 -encoding UTF-8 -d .\target\classes @sources
if ($LASTEXITCODE -ne 0) { throw 'Compilation échouée.' }
```

## Exécuter les vérifications déjà compilées

```powershell
java '-Dfile.encoding=UTF-8' '-Dstdout.encoding=UTF-8' '-Dstderr.encoding=UTF-8' -cp .\target\classes fr.td.Verifications
if ($LASTEXITCODE -ne 0) { throw 'Vérifications échouées.' }
```

Résultat attendu : `68 / 68 vérifications réussies`.
Les dates sont fixes ; les contrôles ne dépendent pas du jour d'exécution.

Les vérifications sont un programme Java, pas des tests JUnit : `mvn test`
seul ne lance pas `Verifications.main()`.

## Créer et lancer un JAR exécutable

Après compilation, avec `jar` et `java` dans le `PATH` :

```powershell
jar --create --file .\target\velocite.jar --main-class fr.td.Verifications -C .\target\classes .
java '-Dfile.encoding=UTF-8' '-Dstdout.encoding=UTF-8' '-Dstderr.encoding=UTF-8' -jar .\target\velocite.jar
```

## Utiliser Maven, si installé

Vérifier sa présence puis compiler et exécuter le programme :

```powershell
mvn -version
mvn compile
java '-Dfile.encoding=UTF-8' '-Dstdout.encoding=UTF-8' '-Dstderr.encoding=UTF-8' -cp .\target\classes fr.td.Verifications
```

Pour reconstruire le JAR Maven depuis zéro :

```powershell
mvn clean package
java '-Dfile.encoding=UTF-8' '-Dstdout.encoding=UTF-8' '-Dstderr.encoding=UTF-8' -cp .\target\td-ddd-1.0.jar fr.td.Verifications
```

Maven peut télécharger ses plugins s'ils ne sont pas déjà en cache. Le script
`verifier.ps1` et les commandes directes du JDK fonctionnent sans téléchargement.
Les commandes Maven n'ont pas été exécutées dans l'environnement de validation,
où Maven n'est pas installé.

## Ouvrir dans IntelliJ ou VS Code

Ouvrir ce dossier, sélectionner un JDK 17 ou supérieur, puis lancer
[`Verifications.java`](src/main/java/fr/td/Verifications.java) avec
`Run 'Verifications.main()'`. Le résultat est le même qu'avec le script PowerShell.

## Documents et génération du dossier Word

| Fichier | Contenu |
| --- | --- |
| [Sujet VéloCité](Consignes/Sujet_VeloCite.docx) | Dossier client et règles V1 à V18 |
| [Nouveau modèle](Consignes/Modele_Dossier_de_modelisation.docx) | Consignes actualisées pour les neuf sections |
| [Dossier Word rempli](Consignes/Modele_Dossier_de_modelisation_PONTON_SUN_PORTAILLER.docx) | Dossier de Romain, Raphaël et David, avec la répartition des sections |
| [Dossier Markdown](docs/Dossier_modelisation.md) | Texte éditable, grille, contextes, ACL, domain service, policy et code exact de SC1 à SC3 |
| [Modèle v1](docs/modele-v1.md) | Instantané historique conservé |
| [Figures](docs/figures) | Schémas intégrés au Word, dont une reconstitution explicitement signalée du flux d'Event Storming |

Pour générer une version Word de contrôle avec Python 3 et sa bibliothèque
standard, sans installer de paquet :

Fermer aussi les versions de contrôle déjà ouvertes dans Word avant de les régénérer.

```powershell
python --version
python .\scripts\generer_dossier.py
```

Le résultat est écrit dans
`target/dossier-modelisation/Dossier_VeloCite_Equipe.docx`.
Pour choisir un autre fichier de contrôle :

```powershell
python .\scripts\generer_dossier.py --sortie .\target\dossier-modelisation\Dossier_VeloCite_actualise.docx
```

Pour remplacer le dossier rempli dans `Consignes`, enregistrer et fermer ce
document dans Word, puis lancer :

```powershell
python .\scripts\generer_dossier.py --appliquer
```

Le nouveau modèle vierge est conservé. Une sauvegarde du dossier remplacé est
placée dans `target/dossier-modelisation/Dossier_rempli_avant_revision.docx`.
La photo réelle du mur d'Event Storming reste à ajouter ; le schéma proposé
est identifié comme une reconstitution.

## Organisation et périmètre

```text
src/main/java/fr/td/
  Verifications.java       Programme de vérification et scénarios SC1–SC3
  Verificateur.java        Outil fourni, conservé intact
  location/                Contexte core : Location (avec la disponibilité des vélos)
    Usager.java            Agrégat principal : V2, V3, V10, V16, V17
    Location.java          Entité interne immuable d'Usager
    Velo.java              Vélo louable : V4, V5, V8, V11, V13, H3, H6
    Reservation.java       Délai V6 et annulation pour panne H1
    VelosLouablesPour.java Domain service de sélection des vélos
    AnnulationReservationApresPanne.java  Policy H1
    LocationCommencee.java, LocationTerminee.java, VeloMisHorsService.java…  Événements
  facturation/             Contexte Offre et facturation
    CalculDuPrixDeLaCourse.java  Domain service du prix (Tarifs en vigueur)
    CourseFacturee.java    Agrégat : débit unique, impayé, régularisation
    DebitRefuse.java       Événement produit par CourseFacturee
    BlocageApresDebitRefuse.java  Policy V17 vers l'agrégat Usager
  exploitation/            Contexte Exploitation : le Vélo vu par l'atelier (2e modèle)
  integration/             ACL PaySûr : réponse simulée et traduction
docs/                      Dossier Markdown, modèle initial et figures
scripts/generer_dossier.py Génération du dossier Word
scripts/generer_figures.ps1  Redessine context maps et modèle du cœur
verifier.ps1               Compilation et vérifications sans Maven
pom.xml                    Configuration Java 17 pour Maven et l'IDE
```

Les règles codées couvrent les conditions de départ, la restitution, les
tarifs et gratuités, les pannes, le contrôle atelier et les impayés. Chaque
commande acceptée renvoie un événement au passé (record) ; chaque invariant a
une vérification d'acceptation et une de refus. L'ACL traduit `AUTHORIZED` et
`EXPIRED_CARD` et refuse un code inconnu. Dans SC3, `CourseFacturee` produit
`DebitRefuse` et la policy `BlocageApresDebitRefuse` envoie `bloquerPourImpaye()`
à l'agrégat Usager. Deux domain services : `CalculDuPrixDeLaCourse` (prix) et
`VelosLouablesPour` (vélos proposés).

H1 est couverte par quatre vérifications : la policy
`AnnulationReservationApresPanne`, déclenchée par `VeloMisHorsService`, distingue annulation pour panne et
expiration ordinaire. L'annulation produit un événement pour prévenir l'usager,
sans report automatique ; aucun appel à NotiFlash n'est effectué.

Restent à intégrer : exclusivité et déverrouillage d'une réservation V6,
compteur sur sept jours et sanction V7, planning V14, redistribution V15,
perte après 24 heures V18, affectation de mission V11 et volet réservation de
V17. Les systèmes externes sont simulés ; la cohérence reste locale avec des
commandes séquentielles sur une instance de référence par identifiant.

## Nettoyer les fichiers générés

Depuis la racine du projet, cette commande supprime uniquement le dossier
`target`, y compris les JAR, versions Word de contrôle et sauvegardes qu'il contient :

```powershell
if (Test-Path -LiteralPath .\target) {
    Remove-Item -LiteralPath .\target -Recurse -Force
}
```

Relancer ensuite `verifier.ps1` pour Java et `scripts/generer_dossier.py` pour
recréer le dossier Word. Les sources, figures et documents de `Consignes` sont conservés.

## Examiner les changements avec Git

```powershell
git status --short
git diff --check
git diff --stat
```

Dépôt configuré : [romain-ponton/td-d-part](https://github.com/romain-ponton/td-d-part).
