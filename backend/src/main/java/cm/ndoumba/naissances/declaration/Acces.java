package cm.ndoumba.naissances.declaration;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import cm.ndoumba.naissances.compte.CompteConnecte;
import cm.ndoumba.naissances.compte.Role;

/** Qui voit et qui modifie une déclaration. L'administrateur gère les comptes, pas les dossiers. */
final class Acces {

	private Acces() {
	}

	static Set<Statut> statutsVisibles(Role role) {
		return switch (role) {
			case PARENT, AGENT -> EnumSet.allOf(Statut.class);
			case OFFICIER -> EnumSet.of(Statut.TRANSMISE, Statut.VALIDEE, Statut.REJETEE);
			case ADMIN -> EnumSet.noneOf(Statut.class);
		};
	}

	static boolean peutVoir(CompteConnecte compte, Declaration d) {
		return switch (compte.getRole()) {
			case PARENT -> estAuteurEnLigne(compte, d);
			case AGENT -> d.getStatut() != Statut.BROUILLON || d.getCanal() == Canal.GUICHET;
			case OFFICIER, ADMIN -> statutsVisibles(compte.getRole()).contains(d.getStatut());
		};
	}

	/** Un agent corrige les dossiers du guichet, jamais ceux qu'un parent a remplis en ligne. */
	static boolean peutModifier(CompteConnecte compte, Declaration d) {
		return switch (compte.getRole()) {
			case PARENT -> estAuteurEnLigne(compte, d);
			case AGENT -> d.getCanal() == Canal.GUICHET;
			case OFFICIER, ADMIN -> false;
		};
	}

	static boolean peutFaire(CompteConnecte compte, Declaration d, Action action) {
		return action.roles.contains(compte.getRole()) && (action != Action.SOUMETTRE || peutModifier(compte, d));
	}

	static List<Action> actionsPossibles(CompteConnecte compte, Declaration d) {
		return Arrays.stream(Action.values())
			.filter(a -> a.departs.contains(d.getStatut()) && peutFaire(compte, d, a))
			.toList();
	}

	private static boolean estAuteurEnLigne(CompteConnecte compte, Declaration d) {
		return d.getCanal() == Canal.EN_LIGNE && d.getSaisieParId() == compte.getId();
	}

}
