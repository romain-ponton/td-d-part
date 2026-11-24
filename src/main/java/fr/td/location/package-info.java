/**
 * Contexte Location (core), qui inclut la disponibilité des vélos louables.
 * Agrégat principal Usager (V2, V3, V10, V16, V17) avec son entité interne Location ;
 * agrégats Velo (V4, V5, V8, V11, V13, H3, H6) et Reservation (délai V6, H1).
 * Chaque commande acceptée renvoie un événement au passé ; les agrégats se référencent
 * par identifiant. Domain service VelosLouablesPour ; policy AnnulationReservationApresPanne.
 * Les commandes sont séquentielles sur une instance de référence par identifiant (H9).
 */
package fr.td.location;
