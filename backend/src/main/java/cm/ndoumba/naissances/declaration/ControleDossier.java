package cm.ndoumba.naissances.declaration;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import cm.ndoumba.naissances.acte.Polices;
import cm.ndoumba.naissances.commun.Horloge;
import cm.ndoumba.naissances.commun.RegleException;
import cm.ndoumba.naissances.declaration.PieceJointe.Type;

/** Vérifie qu'un dossier est complet et dans les délais avant son envoi à la mairie. */
@Component
class ControleDossier {

	private static final String OBLIGATOIRE = "Obligatoire";

	private final int delaiJours;

	private final Polices polices;

	ControleDossier(@Value("${app.declaration.delai-jours}") int delaiJours, Polices polices) {
		this.delaiJours = delaiJours;
		this.polices = polices;
	}

	void verifierPere(Contenu c) {
		if (c.pere() != null && !Boolean.TRUE.equals(c.pereDeclare())) {
			throw new RegleException(HttpStatus.BAD_REQUEST, "PERE_NON_DECLARE",
					"Le père n'est nommé que si les parents sont mariés ou s'il a reconnu l'enfant");
		}
	}

	void verifierContenu(Contenu c) {
		refuserSi(erreursContenu(c));
	}

	void verifierEnvoi(Contenu c, List<PieceJointe> pieces, Instant premierEnvoi) {
		var erreurs = erreursContenu(c);
		boolean pere = Boolean.TRUE.equals(c.pereDeclare());
		exigerPiece(erreurs, pieces, Type.CERTIFICAT_NAISSANCE);
		exigerPiece(erreurs, pieces, Type.PIECE_IDENTITE_MERE);
		if (pere) {
			exigerPiece(erreurs, pieces, Type.PIECE_IDENTITE_PERE);
		}
		else if (contient(pieces, Type.PIECE_IDENTITE_PERE)) {
			erreurs.put("pieces.PIECE_IDENTITE_PERE", "À retirer, le père n'est pas déclaré");
		}
		refuserSi(erreurs);

		var envoi = (premierEnvoi != null ? premierEnvoi : Instant.now()).atZone(Horloge.CAMEROUN).toLocalDate();
		if (c.enfant().dateNaissance().plusDays(delaiJours).isBefore(envoi)) {
			throw new RegleException(HttpStatus.CONFLICT, "DELAI_DEPASSE",
					"Le délai de " + delaiJours + " jours est dépassé, il faut se présenter à la mairie");
		}
	}

	private Map<String, String> erreursContenu(Contenu c) {
		var erreurs = new TreeMap<String, String>();
		var d = c.declarant() != null ? c.declarant() : new Declarant(null, null, null, null);
		exiger(erreurs, "declarant.nom", d.nom());
		imprimable(erreurs, "declarant.prenoms", d.prenoms());
		exiger(erreurs, "declarant.qualite", d.qualite());
		exiger(erreurs, "declarant.telephone", d.telephone());

		var e = c.enfant() != null ? c.enfant() : new Enfant(null, null, null, null, null, null, null);
		exiger(erreurs, "enfant.nom", e.nom());
		exiger(erreurs, "enfant.prenoms", e.prenoms());
		exiger(erreurs, "enfant.sexe", e.sexe());
		exiger(erreurs, "enfant.dateNaissance", e.dateNaissance());
		exiger(erreurs, "enfant.heureNaissance", e.heureNaissance());
		exiger(erreurs, "enfant.lieuNaissance", e.lieuNaissance());
		imprimable(erreurs, "enfant.etablissementSante", e.etablissementSante());
		if (e.dateNaissance() != null && e.dateNaissance().isAfter(Horloge.aujourdhui())) {
			erreurs.put("enfant.dateNaissance", "Dans le futur");
		}

		exiger(erreurs, "pereDeclare", c.pereDeclare());
		exigerIdentite(erreurs, "mere", c.mere(), e.dateNaissance());
		if (Boolean.TRUE.equals(c.pereDeclare())) {
			exigerIdentite(erreurs, "pere", c.pere(), e.dateNaissance());
		}
		return erreurs;
	}

	// Les prénoms restent facultatifs : certaines personnes n'en ont pas
	private void exigerIdentite(Map<String, String> erreurs, String qui, Identite identite, LocalDate naissance) {
		var i = identite != null ? identite : new Identite(null, null, null, null, null, null, null, null);
		exiger(erreurs, qui + ".nom", i.nom());
		imprimable(erreurs, qui + ".prenoms", i.prenoms());
		exiger(erreurs, qui + ".dateNaissance", i.dateNaissance());
		exiger(erreurs, qui + ".lieuNaissance", i.lieuNaissance());
		exiger(erreurs, qui + ".nationalite", i.nationalite());
		exiger(erreurs, qui + ".profession", i.profession());
		exiger(erreurs, qui + ".domicile", i.domicile());
		exiger(erreurs, qui + ".numeroPieceIdentite", i.numeroPieceIdentite());
		if (i.dateNaissance() != null && naissance != null && !i.dateNaissance().isBefore(naissance)) {
			erreurs.put(qui + ".dateNaissance", "Doit précéder la naissance de l'enfant");
		}
	}

	private void exiger(Map<String, String> erreurs, String champ, Object valeur) {
		if (valeur == null || valeur instanceof String texte && texte.isBlank()) {
			erreurs.put(champ, OBLIGATOIRE);
		}
		else if (valeur instanceof String texte) {
			imprimable(erreurs, champ, texte);
		}
	}

	private void imprimable(Map<String, String> erreurs, String champ, String texte) {
		if (!polices.peutEcrire(texte)) {
			erreurs.put(champ, "Contient un caractère impossible à imprimer sur l'acte");
		}
	}

	private static void exigerPiece(Map<String, String> erreurs, List<PieceJointe> pieces, Type type) {
		if (!contient(pieces, type)) {
			erreurs.put("pieces." + type, OBLIGATOIRE);
		}
	}

	private static boolean contient(List<PieceJointe> pieces, Type type) {
		return pieces.stream().anyMatch(p -> p.getType() == type);
	}

	private static void refuserSi(Map<String, String> erreurs) {
		if (!erreurs.isEmpty()) {
			throw new RegleException(HttpStatus.BAD_REQUEST, "DECLARATION_INCOMPLETE",
					"La déclaration est incomplète ou incohérente", erreurs);
		}
	}

}
