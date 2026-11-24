package fr.td.location;

import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Domain service : croise les droits d'un usager et les états de plusieurs vélos.
 * Aucun agrégat ne possède ces deux ensembles d'informations.
 * Le résultat ne réserve rien : louer() revérifie les invariants au départ.
 */
public final class VelosLouablesPour {
    public List<VeloId> calculer(Usager usager, Collection<Velo> velos, Instant instant) {
        Objects.requireNonNull(usager, "L'usager est obligatoire.");
        Objects.requireNonNull(velos, "Les vélos candidats sont obligatoires.");
        Objects.requireNonNull(instant, "La date est obligatoire.");
        Set<VeloId> disponibles = new LinkedHashSet<>();
        for (Velo velo : velos) {
            Objects.requireNonNull(velo, "Un vélo candidat ne peut pas être absent.");
            if (usager.peutLouerA(instant) && velo.estLouable(instant)) {
                disponibles.add(velo.id());
            }
        }
        return List.copyOf(disponibles);
    }
}
