package cm.ndoumba.naissances.declaration;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.Size;

/** Renseignements sur le père ou la mère, dans l'ordre du formulaire officiel. */
@Embeddable
public record Identite(@Size(max = 100) String nom, @Size(max = 150) String prenoms,
		@Column(name = "date_naissance") LocalDate dateNaissance,
		@Column(name = "lieu_naissance") @Size(max = 150) String lieuNaissance, @Size(max = 80) String nationalite,
		@Size(max = 120) String profession, @Size(max = 200) String domicile,
		@Column(name = "numero_piece_identite") @Size(max = 50) String numeroPieceIdentite) {
}
