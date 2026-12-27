package cm.ndoumba.naissances.declaration;

import java.time.Instant;
import java.util.List;

import cm.ndoumba.naissances.acte.ActeVue;

/** Dossier complet. « actions » dit au site quels boutons afficher. */
record DeclarationVue(Long id, String reference, Statut statut, Canal canal, long version, Instant creeLe,
		Instant modifieeLe, Instant soumiseLe, Contenu contenu, List<PieceVue> pieces, List<EtapeVue> historique,
		boolean modifiable, List<Action> actions, ActeVue acte) {

	record PieceVue(Long id, PieceJointe.Type type, String nomFichier, String typeMime, long taille) {

		static PieceVue de(PieceJointe p) {
			return new PieceVue(p.getId(), p.getType(), p.getNomFichier(), p.getTypeMime(), p.getTaille());
		}

	}

	/** « auteur » est vide pour un parent : il n'a pas à connaître le nom de l'agent. */
	record EtapeVue(Statut ancien, Statut nouveau, String commentaire, Instant date, String auteur) {
	}

	record Resume(Long id, String reference, Statut statut, Canal canal, Instant modifieeLe, Instant soumiseLe,
			String enfantNom, String enfantPrenoms) {

		static Resume de(Declaration d) {
			var enfant = d.contenu().enfant();
			return new Resume(d.getId(), d.getReference(), d.getStatut(), d.getCanal(), d.getModifieeLe(),
					d.getSoumiseLe(), enfant != null ? enfant.nom() : null, enfant != null ? enfant.prenoms() : null);
		}

	}

	record PageDeclarations(List<Resume> declarations, int page, int pages, long total) {
	}

}
