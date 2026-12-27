package cm.ndoumba.naissances.acte;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Sur un acte, une date en chiffres est reprise en toutes lettres (ordonnance 81/002, article 16). */
final class DatesEnLettres {

	private static final String[] UNITES = { "", "un", "deux", "trois", "quatre", "cinq", "six", "sept", "huit",
			"neuf", "dix", "onze", "douze", "treize", "quatorze", "quinze", "seize", "dix-sept", "dix-huit",
			"dix-neuf" };

	private static final String[] DIZAINES = { "", "", "vingt", "trente", "quarante", "cinquante", "soixante" };

	private static final String[] MOIS = { "janvier", "février", "mars", "avril", "mai", "juin", "juillet", "août",
			"septembre", "octobre", "novembre", "décembre" };

	private static final DateTimeFormatter CHIFFRES = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	private DatesEnLettres() {
	}

	static String ecrire(LocalDate date) {
		String jour = date.getDayOfMonth() == 1 ? "premier" : nombre(date.getDayOfMonth());
		return CHIFFRES.format(date) + ", " + jour + " " + MOIS[date.getMonthValue() - 1] + " " + nombre(date.getYear());
	}

	/** De 1 à 2999. Dans une date, « cent » et « vingt » ne prennent jamais de s : l'an mille neuf cent. */
	static String nombre(int n) {
		if (n >= 1000) {
			String milliers = n >= 2000 ? UNITES[n / 1000] + " mille" : "mille";
			return assembler(milliers, n % 1000);
		}
		if (n >= 100) {
			String centaines = n >= 200 ? UNITES[n / 100] + " cent" : "cent";
			return assembler(centaines, n % 100);
		}
		if (n < 20) {
			return UNITES[n];
		}
		if (n >= 80) {
			return n == 80 ? "quatre-vingt" : "quatre-vingt-" + UNITES[n - 80];
		}
		int dizaine = n >= 70 ? 6 : n / 10;
		int reste = n - dizaine * 10;
		if (reste == 0) {
			return DIZAINES[dizaine];
		}
		return DIZAINES[dizaine] + (reste == 1 || reste == 11 ? " et " : "-") + UNITES[reste];
	}

	private static String assembler(String debut, int reste) {
		return reste == 0 ? debut : debut + " " + nombre(reste);
	}

}
