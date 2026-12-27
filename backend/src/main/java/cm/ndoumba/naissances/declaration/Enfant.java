package cm.ndoumba.naissances.declaration;

import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.constraints.Size;

@Embeddable
public record Enfant(@Column(name = "enfant_nom") @Size(max = 100) String nom,
		@Column(name = "enfant_prenoms") @Size(max = 150) String prenoms,
		@Column(name = "enfant_sexe") @Enumerated(EnumType.STRING) Sexe sexe,
		@Column(name = "date_naissance") LocalDate dateNaissance,
		@Column(name = "heure_naissance") LocalTime heureNaissance,
		@Column(name = "lieu_naissance") @Size(max = 150) String lieuNaissance,
		@Column(name = "etablissement_sante") @Size(max = 150) String etablissementSante) {

	public enum Sexe {

		F, M

	}

}
