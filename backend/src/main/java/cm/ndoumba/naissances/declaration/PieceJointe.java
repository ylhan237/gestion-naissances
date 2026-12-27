package cm.ndoumba.naissances.declaration;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** Description d'un fichier. Le fichier lui-même est dans le stockage, sous cleStockage. */
@Entity
class PieceJointe {

	enum Type {

		CERTIFICAT_NAISSANCE, PIECE_IDENTITE_PERE, PIECE_IDENTITE_MERE, AUTRE

	}

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private Long declarationId;

	@Enumerated(EnumType.STRING)
	private Type type;

	private String nomFichier;

	private String typeMime;

	private long taille;

	private String sha256;

	private String cleStockage;

	private Instant ajouteeLe = Instant.now();

	protected PieceJointe() {
	}

	PieceJointe(Long declarationId, Type type, String nomFichier, String typeMime, long taille, String sha256,
			String cleStockage) {
		this.declarationId = declarationId;
		this.type = type;
		this.nomFichier = nomFichier;
		this.typeMime = typeMime;
		this.taille = taille;
		this.sha256 = sha256;
		this.cleStockage = cleStockage;
	}

	Long getId() {
		return id;
	}

	Type getType() {
		return type;
	}

	String getNomFichier() {
		return nomFichier;
	}

	String getTypeMime() {
		return typeMime;
	}

	long getTaille() {
		return taille;
	}

	String getSha256() {
		return sha256;
	}

	String getCleStockage() {
		return cleStockage;
	}

}
