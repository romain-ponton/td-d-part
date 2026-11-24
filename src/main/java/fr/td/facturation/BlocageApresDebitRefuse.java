package fr.td.facturation;

import fr.td.location.CompteBloque;
import fr.td.location.Usager;
import java.util.Objects;

/**
 * Policy V17 : quand le débit d'une course est refusé (CourseFacturee),
 * alors bloquer le compte de l'usager (agrégat Usager du core).
 * La policy ne vérifie aucune règle métier : c'est l'Usager qui applique V17.
 */
public final class BlocageApresDebitRefuse {
    public CompteBloque quand(DebitRefuse evenement, Usager usager) {
        Objects.requireNonNull(evenement, "L'événement est obligatoire.");
        Objects.requireNonNull(usager, "L'usager est obligatoire.");
        if (!evenement.usagerId().equals(usager.id())) {
            throw new IllegalArgumentException("Le débit refusé concerne un autre usager.");
        }
        return usager.bloquerPourImpaye(evenement.locationId());
    }
}
