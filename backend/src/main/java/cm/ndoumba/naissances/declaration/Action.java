package cm.ndoumba.naissances.declaration;

import java.util.Set;

import cm.ndoumba.naissances.compte.Role;

import static cm.ndoumba.naissances.declaration.Statut.A_CORRIGER;
import static cm.ndoumba.naissances.declaration.Statut.BROUILLON;
import static cm.ndoumba.naissances.declaration.Statut.EN_VERIFICATION;
import static cm.ndoumba.naissances.declaration.Statut.REJETEE;
import static cm.ndoumba.naissances.declaration.Statut.SOUMISE;
import static cm.ndoumba.naissances.declaration.Statut.TRANSMISE;
import static cm.ndoumba.naissances.declaration.Statut.VALIDEE;

/**
 * Tout le circuit d'une déclaration : qui fait quoi, depuis quel statut, vers lequel.
 */
public enum Action {

	SOUMETTRE(Set.of(BROUILLON, A_CORRIGER), SOUMISE, Set.of(Role.PARENT, Role.AGENT), false),
	PRENDRE_EN_CHARGE(Set.of(SOUMISE), EN_VERIFICATION, Set.of(Role.AGENT), false),
	DEMANDER_CORRECTION(Set.of(EN_VERIFICATION), A_CORRIGER, Set.of(Role.AGENT), true),
	TRANSMETTRE(Set.of(EN_VERIFICATION), TRANSMISE, Set.of(Role.AGENT), false),
	VALIDER(Set.of(TRANSMISE), VALIDEE, Set.of(Role.OFFICIER), false),
	REJETER(Set.of(TRANSMISE), REJETEE, Set.of(Role.OFFICIER), true);

	final Set<Statut> departs;

	final Statut arrivee;

	final Set<Role> roles;

	final boolean motifObligatoire;

	Action(Set<Statut> departs, Statut arrivee, Set<Role> roles, boolean motifObligatoire) {
		this.departs = departs;
		this.arrivee = arrivee;
		this.roles = roles;
		this.motifObligatoire = motifObligatoire;
	}

}
