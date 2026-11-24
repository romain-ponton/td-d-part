package fr.td.integration;

import fr.td.location.Caution;
import fr.td.location.Montant;
import java.util.Objects;

/** ACL : traduit les codes cités dans le dossier client sans appeler PaySûr. */
public final class TraductionCautionPaySur {
    public Caution traduire(ReponseCautionPaySur reponse) {
        Objects.requireNonNull(reponse, "La réponse PaySûr est obligatoire.");
        boolean autorisee = switch (reponse.code()) {
            case "AUTHORIZED" -> true;
            case "EXPIRED_CARD" -> false;
            default -> throw new IllegalArgumentException("Code PaySûr inconnu : " + reponse.code());
        };
        return new Caution(new Montant(reponse.montantCentimes()), reponse.expiration(), autorisee);
    }
}
