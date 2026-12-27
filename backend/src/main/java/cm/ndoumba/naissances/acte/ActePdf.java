package cm.ndoumba.naissances.acte;

import java.awt.Color;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState;
import org.apache.pdfbox.util.Matrix;
import org.springframework.stereotype.Component;

import cm.ndoumba.naissances.commun.Horloge;
import cm.ndoumba.naissances.declaration.Declarant;
import cm.ndoumba.naissances.declaration.Enfant.Sexe;
import cm.ndoumba.naissances.declaration.Identite;

/** Dessine l'acte sur une page A4, dans l'ordre du formulaire bilingue camerounais. */
@Component
class ActePdf {

	private static final float MARGE = 48;

	private static final float LARGEUR = PDRectangle.A4.getWidth();

	private static final float COLONNE = 252;

	private static final float DEBUT_CORPS = 660;

	private static final float FIN_CORPS = 200;

	/** Espace entre deux groupes, en nombre de lignes. */
	private static final float ESPACE_GROUPE = 0.7f;

	private static final Color BLEU = new Color(0x2A35C9);

	private static final Color NUIT = new Color(0x0D1240);

	private static final Color GRIS = new Color(0x5A607E);

	private static final Color TRAIT = new Color(0xD5D8EA);

	private static final Color VERT_DRAPEAU = new Color(0x007A5E);

	private static final Color ROUGE_DRAPEAU = new Color(0xCE1126);

	private static final Color JAUNE_DRAPEAU = new Color(0xFCD116);

	private static final DateTimeFormatter MOMENT = DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm")
		.withZone(Horloge.CAMEROUN);

	private final Polices polices;

	ActePdf(Polices polices) {
		this.polices = polices;
	}

	/** Une ligne de l'acte. Un libellé vide marque la fin d'un groupe. */
	private record Rubrique(String francais, String anglais, String valeur) {

		static final Rubrique SEPARATEUR = new Rubrique("", "", "");

	}

	byte[] dessiner(ContenuActe acte, String code, String adresseVerification) {
		try (var document = new PDDocument(); var sortie = new ByteArrayOutputStream()) {
			var page = new PDPage(PDRectangle.A4);
			document.addPage(page);
			document.getDocumentInformation().setTitle("Acte de naissance " + acte.numero() + " (SPÉCIMEN)");
			document.getDocumentCatalog().setLanguage("fr");
			var normale = PDType0Font.load(document, new ByteArrayInputStream(polices.normale));
			var grasse = PDType0Font.load(document, new ByteArrayInputStream(polices.grasse));
			try (var flux = new PDPageContentStream(document, page)) {
				var plume = new Plume(flux, normale, grasse);
				filigrane(plume);
				entete(plume, acte);
				corps(plume, rubriques(acte));
				signatures(plume, acte);
				qrCode(plume, code, adresseVerification);
			}
			document.save(sortie);
			return sortie.toByteArray();
		}
		catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static List<Rubrique> rubriques(ContenuActe acte) {
		var c = acte.declaration();
		var e = c.enfant();
		var r = new ArrayList<Rubrique>();
		r.add(new Rubrique("Nom de l’enfant", "Surname of the child", majuscules(e.nom())));
		r.add(new Rubrique("Prénoms de l’enfant", "Given names of the child", e.prenoms()));
		r.add(new Rubrique(e.sexe() == Sexe.F ? "Née le" : "Né le", "Born on the", DatesEnLettres.ecrire(e.dateNaissance())
				+ ", à " + DateTimeFormatter.ofPattern("HH 'h' mm").format(e.heureNaissance())));
		r.add(new Rubrique("À", "At", joindre(", ", e.etablissementSante(), e.lieuNaissance())));
		r.add(new Rubrique("De sexe", "Sex", e.sexe() == Sexe.F ? "Féminin" : "Masculin"));
		r.add(Rubrique.SEPARATEUR);
		// Père non déclaré : rubriques vides. La mention « père inconnu » est interdite (article 34)
		r.addAll(parent("De", "Of", "Né à", "Domicilié à", c.pere()));
		r.add(Rubrique.SEPARATEUR);
		r.addAll(parent("Et de", "And of", "Née à", "Domiciliée à", c.mere()));
		r.add(Rubrique.SEPARATEUR);
		r.add(new Rubrique("Dressé le", "Drawn up on the", DatesEnLettres.ecrire(acte.etabliLe())));
		r.add(new Rubrique("Sur la déclaration de", "In accordance with the declaration of", declarant(c.declarant())));
		r.add(new Rubrique("Par nous, officier d’état civil", "By us, civil status registrar", acte.officier().nom()));
		r.add(new Rubrique("Assisté de, secrétaire d’état civil", "In the presence of, secretary",
				acte.secretaire().nom()));
		return r;
	}

	private static List<Rubrique> parent(String qui, String who, String ne, String domicilie, Identite identite) {
		var i = identite != null ? identite : new Identite(null, null, null, null, null, null, null, null);
		LocalDate naissance = i.dateNaissance();
		return List.of(new Rubrique(qui, who, joindre(" ", majuscules(i.nom()), i.prenoms())),
				new Rubrique(ne, "Born at", i.lieuNaissance()),
				new Rubrique("Le", "On the", naissance == null ? "" : DatesEnLettres.ecrire(naissance)),
				new Rubrique(domicilie, "Resident at", i.domicile()),
				new Rubrique("Profession", "Occupation", i.profession()),
				new Rubrique("Nationalité", "Nationality", i.nationalite()),
				new Rubrique("Document de référence", "Reference document", i.numeroPieceIdentite()));
	}

	private static String declarant(Declarant d) {
		String qualite = switch (d.qualite()) {
			case PERE -> "père";
			case MERE -> "mère";
			case AUTRE -> "déclarant";
		};
		return joindre(" ", majuscules(d.nom()), d.prenoms()) + ", " + qualite;
	}

	private static String majuscules(String texte) {
		return texte == null ? null : texte.toUpperCase(Locale.FRENCH);
	}

	private static String joindre(String separateur, String... textes) {
		return Stream.of(textes).filter(t -> t != null && !t.isBlank()).collect(Collectors.joining(separateur));
	}

	private void filigrane(Plume p) throws IOException {
		p.flux.saveGraphicsState();
		var transparence = new PDExtendedGraphicsState();
		transparence.setNonStrokingAlphaConstant(0.09f);
		p.flux.setGraphicsStateParameters(transparence);
		p.flux.beginText();
		p.flux.setFont(p.grasse, 118);
		p.flux.setNonStrokingColor(BLEU);
		p.flux.setTextMatrix(Matrix.getRotateInstance(Math.toRadians(52), 135, 160));
		p.flux.showText("SPÉCIMEN");
		p.flux.endText();
		p.flux.restoreGraphicsState();
	}

	private void entete(Plume p, ContenuActe acte) throws IOException {
		var m = acte.mairie();
		float gauche = MARGE + 95;
		float droite = LARGEUR - MARGE - 95;
		colonneEntete(p, gauche, "RÉPUBLIQUE DU CAMEROUN", "Paix, Travail, Patrie", "Région : " + m.region(),
				"Département : " + m.departement(), "Arrondissement : " + m.arrondissement());
		colonneEntete(p, droite, "REPUBLIC OF CAMEROON", "Peace, Work, Fatherland", "Region: " + m.region(),
				"Division: " + m.departement(), "Subdivision: " + m.arrondissement());
		drapeau(p, LARGEUR / 2 - 30, 753, 60, 40);

		p.centrer(LARGEUR / 2, 728, "CENTRE D’ÉTAT CIVIL / CIVIL STATUS REGISTRATION CENTRE", p.normale, 8, GRIS);
		p.centrer(LARGEUR / 2, 716, m.commune(), p.grasse, 9, NUIT);
		p.centrer(LARGEUR / 2, 693, "ACTE DE NAISSANCE / BIRTH CERTIFICATE", p.grasse, 15, BLEU);
		p.centrer(LARGEUR / 2, 676, "N° " + acte.numero(), p.grasse, 11, NUIT);
	}

	private static void colonneEntete(Plume p, float centre, String titre, String... lignes) throws IOException {
		p.centrer(centre, 790, titre, p.grasse, 8.5f, NUIT);
		float y = 778;
		for (String ligne : lignes) {
			p.centrer(centre, y, ligne, p.normale, 7.5f, GRIS);
			y -= 10.5f;
		}
	}

	// Réduit le texte jusqu'à ce que tout tienne sur une page, même avec des noms très longs
	private void corps(Plume p, List<Rubrique> rubriques) throws IOException {
		float taille = 9;
		while (hauteur(p, rubriques, taille) > DEBUT_CORPS - FIN_CORPS && taille > 4) {
			taille -= 0.25f;
		}
		float interligne = taille * 1.62f;
		float y = DEBUT_CORPS - interligne;
		for (var r : rubriques) {
			if (r == Rubrique.SEPARATEUR) {
				p.ligne(MARGE, y + interligne * 0.45f, LARGEUR - MARGE, y + interligne * 0.45f, TRAIT);
				y -= interligne * ESPACE_GROUPE;
				continue;
			}
			p.ecrire(MARGE, y, r.francais(), p.normale, taille, NUIT);
			boolean deuxLignes = libelleSurDeuxLignes(p, r, taille);
			float x = deuxLignes ? MARGE : MARGE + p.largeur(r.francais() + " ", p.normale, taille);
			p.ecrire(x, deuxLignes ? y - interligne * 0.75f : y, "/ " + r.anglais(), p.normale, taille * 0.86f, GRIS);
			var valeur = p.decouper(r.valeur(), p.grasse, taille, LARGEUR - MARGE - COLONNE);
			for (int i = 0; i < valeur.size(); i++) {
				p.ecrire(COLONNE, y - i * interligne, valeur.get(i), p.grasse, taille, NUIT);
			}
			y -= interligne * Math.max(valeur.size(), deuxLignes ? 2 : 1);
		}
	}

	private static float hauteur(Plume p, List<Rubrique> rubriques, float taille) throws IOException {
		float lignes = 0;
		for (var r : rubriques) {
			lignes += r == Rubrique.SEPARATEUR ? ESPACE_GROUPE
					: Math.max(libelleSurDeuxLignes(p, r, taille) ? 2 : 1,
							p.decouper(r.valeur(), p.grasse, taille, LARGEUR - MARGE - COLONNE).size());
		}
		return lignes * taille * 1.62f;
	}

	// L'anglais passe dessous s'il risque de toucher la valeur
	private static boolean libelleSurDeuxLignes(Plume p, Rubrique r, float taille) throws IOException {
		return MARGE + p.largeur(r.francais() + " ", p.normale, taille)
				+ p.largeur("/ " + r.anglais(), p.normale, taille * 0.86f) > COLONNE - 8;
	}

	private void signatures(Plume p, ContenuActe acte) throws IOException {
		signature(p, MARGE + 85, "Le secrétaire d’état civil", "Secretary", acte.secretaire());
		signature(p, LARGEUR - MARGE - 85, "L’officier d’état civil", "Civil status registrar", acte.officier());
		p.centrer(LARGEUR / 2, 28, "SPÉCIMEN, projet de démonstration : données fictives, aucune valeur légale.",
				p.normale, 7, GRIS);
	}

	// L'espace vide reçoit la signature à la main, à la mairie
	private static void signature(Plume p, float centre, String francais, String anglais, Signataire s)
			throws IOException {
		p.centrer(centre, 180, francais, p.grasse, 8.5f, NUIT);
		p.centrer(centre, 169, anglais, p.normale, 7.5f, GRIS);
		p.ligne(centre - 75, 92, centre + 75, 92, GRIS);
		var nom = p.decouper(s.nom(), p.normale, 7.5f, 165);
		float y = 80;
		for (String ligne : nom.subList(0, Math.min(3, nom.size()))) {
			p.centrer(centre, y, ligne, p.normale, 7.5f, NUIT);
			y -= 9.5f;
		}
		p.centrer(centre, y, "Validé en ligne le " + MOMENT.format(s.signeLe()), p.normale, 6.5f, GRIS);
	}

	// Dessiné en traits et non en image : net à toute taille d'impression
	private static void qrCode(Plume p, String code, String adresse) throws IOException {
		BitMatrix matrice;
		try {
			matrice = new QRCodeWriter().encode(adresse, BarcodeFormat.QR_CODE, 0, 0,
					Map.of(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M, EncodeHintType.MARGIN, 0));
		}
		catch (WriterException e) {
			throw new IllegalStateException(e);
		}
		float cote = 88;
		float module = cote / matrice.getWidth();
		float x0 = LARGEUR / 2 - cote / 2;
		float haut = 182;
		p.flux.setNonStrokingColor(Color.WHITE);
		p.flux.addRect(x0 - 8, haut - cote - 8, cote + 16, cote + 16);
		p.flux.fill();
		p.flux.setNonStrokingColor(Color.BLACK);
		for (int ligne = 0; ligne < matrice.getHeight(); ligne++) {
			for (int colonne = 0; colonne < matrice.getWidth(); colonne++) {
				if (matrice.get(colonne, ligne)) {
					p.flux.addRect(x0 + colonne * module, haut - (ligne + 1) * module, module, module);
				}
			}
		}
		p.flux.fill();
		p.centrer(LARGEUR / 2, 76, "Vérifier cet acte / Check this certificate", p.normale, 6.5f, GRIS);
		p.centrer(LARGEUR / 2, 65, String.join("-", code.split("(?<=\\G.{4})")), p.grasse, 8, NUIT);
	}

	/** Drapeau du Cameroun : vert, rouge, jaune, avec une étoile jaune au centre. */
	private static void drapeau(Plume p, float x, float y, float largeur, float hauteur) throws IOException {
		var bandes = new Color[] { VERT_DRAPEAU, ROUGE_DRAPEAU, JAUNE_DRAPEAU };
		for (int i = 0; i < 3; i++) {
			p.flux.setNonStrokingColor(bandes[i]);
			p.flux.addRect(x + i * largeur / 3, y, largeur / 3, hauteur);
			p.flux.fill();
		}
		p.flux.setNonStrokingColor(JAUNE_DRAPEAU);
		for (int i = 0; i < 10; i++) {
			double angle = Math.PI / 2 + i * Math.PI / 5;
			double rayon = hauteur * 0.16 * (i % 2 == 0 ? 1 : 0.382);
			float px = (float) (x + largeur / 2 + rayon * Math.cos(angle));
			float py = (float) (y + hauteur / 2 + rayon * Math.sin(angle));
			if (i == 0) {
				p.flux.moveTo(px, py);
			}
			else {
				p.flux.lineTo(px, py);
			}
		}
		p.flux.closePath();
		p.flux.fill();
	}

	private record Plume(PDPageContentStream flux, PDFont normale, PDFont grasse) {

		float largeur(String texte, PDFont police, float taille) throws IOException {
			return police.getStringWidth(texte) / 1000 * taille;
		}

		void ecrire(float x, float y, String texte, PDFont police, float taille, Color couleur) throws IOException {
			flux.beginText();
			flux.setFont(police, taille);
			flux.setNonStrokingColor(couleur);
			flux.newLineAtOffset(x, y);
			flux.showText(texte);
			flux.endText();
		}

		void centrer(float centre, float y, String texte, PDFont police, float taille, Color couleur)
				throws IOException {
			ecrire(centre - largeur(texte, police, taille) / 2, y, texte, police, taille, couleur);
		}

		void ligne(float x1, float y1, float x2, float y2, Color couleur) throws IOException {
			flux.setStrokingColor(couleur);
			flux.setLineWidth(0.6f);
			flux.moveTo(x1, y1);
			flux.lineTo(x2, y2);
			flux.stroke();
		}

		/** Coupe aux espaces, ou au milieu d'un mot s'il est plus long que la ligne. */
		List<String> decouper(String texte, PDFont police, float taille, float max) throws IOException {
			var lignes = new ArrayList<String>();
			String ligne = "";
			for (String mot : (texte == null ? "" : texte.strip()).split(" +")) {
				String essai = ligne.isEmpty() ? mot : ligne + " " + mot;
				if (largeur(essai, police, taille) <= max) {
					ligne = essai;
					continue;
				}
				if (!ligne.isEmpty()) {
					lignes.add(ligne);
				}
				ligne = "";
				for (int i = 0; i < mot.length(); i += Character.charCount(mot.codePointAt(i))) {
					String lettre = Character.toString(mot.codePointAt(i));
					if (largeur(ligne + lettre, police, taille) > max) {
						lignes.add(ligne);
						ligne = "";
					}
					ligne += lettre;
				}
			}
			lignes.add(ligne);
			return lignes;
		}

	}

}
