package cm.ndoumba.naissances.declaration;

public enum Statut {

	BROUILLON, SOUMISE, EN_VERIFICATION, A_CORRIGER, TRANSMISE, VALIDEE, REJETEE;

	/** Le parent, ou l'agent au guichet, peut encore changer le contenu. */
	boolean modifiable() {
		return this == BROUILLON || this == A_CORRIGER;
	}

	/** L'officier a tranché, le dossier ne bouge plus. */
	boolean decide() {
		return this == VALIDEE || this == REJETEE;
	}

}
