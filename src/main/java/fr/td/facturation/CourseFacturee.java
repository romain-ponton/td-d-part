package fr.td.facturation;

import fr.td.location.LocationId;
import fr.td.location.LocationTerminee;
import fr.td.location.Montant;
import fr.td.location.UsagerId;
import java.util.Objects;

/**
 * Agrégat de la facturation : la ligne facturée d'une location terminée (déverrouillage + minutes).
 * Invariants : une course n'est débitée qu'une fois ; un refus n'est possible que sur une course
 * à débiter ; seule une course impayée peut être régularisée. Identité : la LocationId.
 */
public final class CourseFacturee {
    private final LocationId locationId;
    private final UsagerId usagerId;
    private final Montant montant;
    private EtatCourse etat = EtatCourse.A_DEBITER;

    public CourseFacturee(LocationTerminee location, Montant montant) {
        Objects.requireNonNull(location, "La location terminée est obligatoire.");
        this.locationId = location.locationId();
        this.usagerId = location.usagerId();
        this.montant = Objects.requireNonNull(montant, "Le montant est obligatoire.");
    }

    /** Résultat positif de PaySûr, déjà traduit. */
    public CourseReglee enregistrerDebitAccepte() {
        exiger(EtatCourse.A_DEBITER, "une course n'est débitée qu'une seule fois.");
        etat = EtatCourse.REGLEE;
        return new CourseReglee(usagerId, locationId, montant);
    }

    /** V17 : le refus est publié pour que la policy bloque le compte de l'usager. */
    public DebitRefuse enregistrerDebitRefuse() {
        exiger(EtatCourse.A_DEBITER, "seule une course à débiter peut être refusée.");
        etat = EtatCourse.IMPAYEE;
        return new DebitRefuse(usagerId, locationId, montant);
    }

    /** V17 : le règlement de l'usager solde l'impayé. */
    public CourseReglee regulariser() {
        exiger(EtatCourse.IMPAYEE, "seule une course impayée peut être régularisée.");
        etat = EtatCourse.REGLEE;
        return new CourseReglee(usagerId, locationId, montant);
    }

    private void exiger(EtatCourse attendu, String raison) {
        if (etat != attendu) { throw new IllegalStateException("V17 : " + raison); }
    }

    public LocationId locationId() { return locationId; }
    public UsagerId usagerId() { return usagerId; }
    public Montant montant() { return montant; }
    public EtatCourse etat() { return etat; }

    @Override
    public boolean equals(Object autre) {
        return this == autre || autre instanceof CourseFacturee course && locationId.equals(course.locationId);
    }

    @Override
    public int hashCode() { return locationId.hashCode(); }
}
