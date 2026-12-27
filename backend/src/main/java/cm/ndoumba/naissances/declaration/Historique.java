package cm.ndoumba.naissances.declaration;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

import cm.ndoumba.naissances.compte.Utilisateur;

/** Une ligne par changement de statut. La base refuse toute modification ou suppression. */
@Entity
class Historique {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private Long declarationId;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	private Utilisateur utilisateur;

	@Enumerated(EnumType.STRING)
	private Statut ancienStatut;

	@Enumerated(EnumType.STRING)
	private Statut nouveauStatut;

	private String commentaire;

	private Instant creeLe = Instant.now();

	protected Historique() {
	}

	Historique(Long declarationId, Utilisateur utilisateur, Statut ancien, Statut nouveau, String commentaire) {
		this.declarationId = declarationId;
		this.utilisateur = utilisateur;
		this.ancienStatut = ancien;
		this.nouveauStatut = nouveau;
		this.commentaire = commentaire;
	}

	Utilisateur getUtilisateur() {
		return utilisateur;
	}

	Statut getAncienStatut() {
		return ancienStatut;
	}

	Statut getNouveauStatut() {
		return nouveauStatut;
	}

	String getCommentaire() {
		return commentaire;
	}

	Instant getCreeLe() {
		return creeLe;
	}

}
