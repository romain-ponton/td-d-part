/**
 * Contexte Offre et facturation (supporting).
 * Tarif voté par la métropole, domain service CalculDuPrixDeLaCourse (V9, V10, V12, V16),
 * agrégat CourseFacturee (débit unique, impayé, régularisation) et policy
 * BlocageApresDebitRefuse qui relie le refus de débit à l'agrégat Usager (V17).
 * Dépend du core fr.td.location par ses identifiants, ses value objects et LocationTerminee.
 */
package fr.td.facturation;
