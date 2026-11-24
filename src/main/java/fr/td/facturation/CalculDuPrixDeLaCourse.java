package fr.td.facturation;

import fr.td.location.LocationTerminee;
import fr.td.location.Montant;
import java.time.Duration;
import java.util.Objects;

/**
 * Domain service (section 8 du sujet, « Tarifs en vigueur ») : le prix d'une course dépend
 * de la location terminée (formule, durée, minutes offertes, panne) et du tarif voté chaque
 * année par la métropole. Aucun des deux objets ne possède l'autre : la location ne connaît
 * pas le tarif en vigueur, le tarif ne connaît aucune location.
 * V9, V10, V12, V16 ; H2, H5, H8. Sans état, sans appel à PaySûr.
 */
public final class CalculDuPrixDeLaCourse {
    public Montant montant(LocationTerminee location, Tarif tarif) {
        Objects.requireNonNull(location, "La location terminée est obligatoire.");
        Objects.requireNonNull(tarif, "Le tarif est obligatoire.");
        Duration duree = Duration.between(location.debut(), location.fin());
        long minutes = duree.toMinutes();
        if (duree.compareTo(Duration.ofMinutes(minutes)) > 0) { minutes++; }          // H8
        long gratuites = location.minutesOffertes();                                     // V10, V16, H5
        if (location.formule().estAbonnement()) { gratuites += tarif.minutesGratuitesAbonne(); } // V9
        long payantes = Math.max(0, minutes - gratuites);
        boolean sansDeverrouillage = location.formule().estAbonnement() || location.pourPanne(); // V9, V12, H2
        long fixe = sansDeverrouillage ? 0 : tarif.deverrouillage().centimes();
        return new Montant(Math.addExact(fixe, Math.multiplyExact(payantes, tarif.minute().centimes())));
    }
}
