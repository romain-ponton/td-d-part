# VéloCité

VéloCité modélise un service de location de vélos électriques en libre-service à Tours. Ce projet de **Domain-Driven Design (DDD)** traduit les règles du dossier client en modèle Java et les vérifie avec des scénarios exécutables.

Projet réalisé par Romain Ponton, Raphaël Portailler et David Sun.

## Démarrer sous Windows

Installez un **JDK 17 ou supérieur**. Le script utilise `JAVA_HOME` ou le `javac` disponible dans le `PATH`. Depuis la racine du dépôt, ouvrez PowerShell et lancez la commande suivante.

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\verifier.ps1
```

Le script compile en Java 17 dans `target/classes`, règle l’encodage de la console et exécute les contrôles. Le résultat attendu est **`68 / 68 vérifications réussies`**. La compilation et les contrôles utilisent uniquement le JDK.

Pour indiquer l’emplacement du JDK, ajoutez `-JdkPath 'C:\chemin\vers\le-jdk'` à la commande en adaptant le chemin à votre installation.

### Lancer les contrôles depuis un IDE ou avec Maven

Dans IntelliJ ou VS Code, sélectionnez un JDK 17 ou supérieur et lancez la méthode `main` de la classe de vérification. [Verifications.java](src/main/java/fr/td/Verifications.java)

Avec Maven, lancez `mvn compile`, puis exécutez la classe ci-dessous pour démarrer les contrôles. Cette commande Java sert aussi à relancer les contrôles après une compilation avec le script PowerShell.

```powershell
[Console]::OutputEncoding = [System.Text.UTF8Encoding]::new($false)
java '-Dfile.encoding=UTF-8' '-Dstdout.encoding=UTF-8' '-Dstderr.encoding=UTF-8' -cp .\target\classes fr.td.Verifications
```

### Créer un JAR exécutable

Après compilation, avec `jar` et `java` dans le `PATH`, créez puis lancez le JAR.

```powershell
jar --create --file .\target\velocite.jar --main-class fr.td.Verifications -C .\target\classes .
[Console]::OutputEncoding = [System.Text.UTF8Encoding]::new($false)
java '-Dfile.encoding=UTF-8' '-Dstdout.encoding=UTF-8' '-Dstderr.encoding=UTF-8' -jar .\target\velocite.jar
```

## Comprendre le projet

Le modèle couvre le départ en location, la restitution, les crédits de temps, la tarification, les pannes, le passage à l’atelier et le blocage après un débit refusé.

| Contexte | Responsabilités | Code |
| --- | --- | --- |
| **Location** | Vérifier les droits de l’usager et la disponibilité du vélo, gérer la location et le cycle de la réservation. | [location](src/main/java/fr/td/location/) |
| **Offre et facturation** | Calculer le prix à partir de `LocationTerminee` et du tarif, suivre le débit dans `CourseFacturee` et déclencher le blocage du compte en cas de refus. | [facturation](src/main/java/fr/td/facturation/) |
| **Exploitation** | Suivre l’entrée et la sortie d’un vélo à l’atelier avec son propre modèle de disponibilité. | [exploitation](src/main/java/fr/td/exploitation/) |
| **Intégrations** | Traduire les réponses simulées de PaySûr en objets du domaine à travers une couche anticorruption (ACL). | [integration](src/main/java/fr/td/integration/) |

Les vérifications rejouent notamment trois situations du dossier client.

- **SC1 — Emma** restitue son vélo dans une autre station après avoir signalé une station pleine.
- **SC2 — Vélo 4417** passe hors service après deux signalements et revient en circulation après un contrôle atelier.
- **SC3 — Malik** rend son vélo malgré un renouvellement de caution refusé. Un refus de débit bloque ensuite son compte jusqu’à la régularisation.

Les scénarios utilisent des réponses PaySûr et des relevés Voltrak simulés. L’exclusivité des réservations, le blocage des réservations en cas d’impayé, les sanctions pour expirations répétées, la gestion des interventions, la redistribution et la perte après 24 heures restent à intégrer. [Traçabilité des règles V1 à V18](docs/Dossier_modelisation.md#traçabilité-des-règles-du-dossier-client)

## Lire le dossier de modélisation

| Contenu | Document |
| --- | --- |
| Livrable de l’équipe pour le jour 3 | [Dossier Word J3](Consignes/Modele_Dossier_de_modelisation_PONTON_SUN_PORTAILLER.docx) |
| Glossaire, contextes, modèle, scénarios et hypothèses | [Dossier Markdown](docs/Dossier_modelisation.md) |
| Règles métier et situations détaillées | [Sujet VéloCité](Consignes/Sujet_VeloCite.docx) |
| Modèle vierge utilisé pour le livrable | [Modèle de dossier](Consignes/Modele_Dossier_de_modelisation.docx) |
| Première version et schémas du dossier | [Modèle v1](docs/modele-v1.md) · [Figures](docs/figures/) |

## Régénérer le dossier Word

Avec **Python 3**, depuis la racine du dépôt, générez une version de contrôle dans `target/dossier-modelisation/Dossier_VeloCite_Equipe.docx`.

```powershell
python .\scripts\generer_dossier.py
```

Pour remplacer le Word livré dans `Consignes`, fermez-le d’abord dans Word, puis lancez la commande suivante. Le script sauvegarde la version précédente dans `target/dossier-modelisation/Dossier_rempli_avant_revision.docx`.

```powershell
python .\scripts\generer_dossier.py --appliquer
```

Pour redessiner les deux cartes de contextes et le schéma du cœur dans `docs/figures`, lancez ce script Windows avant de régénérer le Word.

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\generer_figures.ps1
```
