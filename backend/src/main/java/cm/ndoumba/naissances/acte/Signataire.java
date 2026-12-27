package cm.ndoumba.naissances.acte;

import java.time.Instant;

/** Une personne qui a validé en ligne, et à quel moment. */
public record Signataire(long id, String nom, Instant signeLe) {
}
