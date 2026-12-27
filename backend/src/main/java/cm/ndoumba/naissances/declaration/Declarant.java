package cm.ndoumba.naissances.declaration;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Embeddable
public record Declarant(@Column(name = "declarant_nom") @Size(max = 100) String nom,
		@Column(name = "declarant_prenoms") @Size(max = 150) String prenoms,
		@Column(name = "declarant_qualite") @Enumerated(EnumType.STRING) Qualite qualite,
		@Column(name = "declarant_telephone") @Pattern(regexp = "\\+?[0-9]{8,15}") String telephone) {

	public enum Qualite {

		PERE, MERE, AUTRE

	}

}
