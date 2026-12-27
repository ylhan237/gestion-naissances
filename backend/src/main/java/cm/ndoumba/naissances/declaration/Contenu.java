package cm.ndoumba.naissances.declaration;

import jakarta.validation.Valid;

/** Ce que remplit le déclarant. Tout est facultatif dans un brouillon. */
public record Contenu(@Valid Declarant declarant, @Valid Enfant enfant, Boolean pereDeclare, @Valid Identite mere,
		@Valid Identite pere) {
}
