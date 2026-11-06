/**
 * Domaine VéloCité, d'après Consignes/Sujet_VeloCite.docx.
 * Usager porte V2/V3/V17 ; Velo protège la disponibilité V4/V5/V8/V11/V13 ;
 * Location calcule la course V9/V10/V12/V16.
 * VelosLouablesPour croise les droits et disponibilités ; BlocageApresDebitRefuse
 * coordonne V17. L'ACL PaySûr est isolée dans fr.td.integration.
 * Reservation et AnnulationReservationApresPanne distinguent l'annulation H1
 * d'une expiration ordinaire, sans encore implémenter V6/V7 de bout en bout.
 * Les hypothèses H1 à H9 et les règles restantes sont dans docs/Dossier_modelisation.md.
 * Toutes les commandes sont séquentielles sur les instances de référence.
 */
package fr.td.domaine;
