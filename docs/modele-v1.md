# VéloCité — modèle v1 du 6 novembre 2026

Instantané de la première version. Conserver ce fichier lors des révisions J2/J3.
Origine : résumé VéloCité dans `TD_Consignes.docx`, squelette Java et hypothèses
H1 à H8 du dossier de modélisation. Les règles V ne sont pas disponibles.

```mermaid
classDiagram
    class Velo {
        VeloId id
        PourcentageBatterie batterie
        Position position
        boolean enMaintenance
        louer()
        restituer()
        actualiserTelemetrie()
        placerEnMaintenance()
        remettreEnService()
    }
    class Location {
        LocationId id
        VeloId veloId
        CyclisteId cyclisteId
        Instant debut
        Instant fin
    }
    Velo "1" *-- "0..1" Location : en cours
    Velo --> VeloId
    Velo --> PourcentageBatterie
    Velo --> Position
    Location --> LocationId
    Location --> CyclisteId
```

- Racine : Vélo ; Location est une entité interne exposée comme valeur immuable.
- H1 : au plus une location en cours par vélo.
- H2 : départ avec au moins 20 % de batterie, valeur provisoire.
- H3 : autorisation de caution simulée obligatoire.
- H4 : maintenance et location incompatibles ; remise en service explicite.
- H5 : restitution de la bonne location, fin ≥ début ; pas de contrôle de station.
- H6 : dernier relevé reçu retenu, sans interrompre une location.
- H7 : une instance de référence par vélo, commandes séquentielles et identifiants uniques fournis.
- H8 : acteurs et frontières de contexte proposés à partir du résumé.

Règles orphelines : inventaire V inconnu ; stations, quotas par cycliste,
tarification et redistribution non modélisés. Les systèmes externes sont simulés.
