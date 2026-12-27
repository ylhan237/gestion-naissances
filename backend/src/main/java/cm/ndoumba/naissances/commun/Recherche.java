package cm.ndoumba.naissances.commun;

/** Recherche d'un texte n'importe où dans un champ, avec LIKE. */
public final class Recherche {

	private Recherche() {
	}

	/** « % » et « _ » tapés par l'agent sont cherchés tels quels. */
	public static String motif(String texte) {
		return "%" + texte.strip().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
	}

}
