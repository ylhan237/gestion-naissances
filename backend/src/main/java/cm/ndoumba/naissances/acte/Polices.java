package cm.ndoumba.naissances.acte;

import java.io.IOException;
import java.util.Locale;

import org.apache.fontbox.ttf.CmapLookup;
import org.apache.fontbox.ttf.TTFParser;
import org.apache.fontbox.ttf.TrueTypeFont;
import org.apache.pdfbox.io.RandomAccessReadBuffer;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/** Noto Sans, qui couvre aussi les lettres des langues camerounaises (ɛ, ɔ, ŋ, ɓ). */
@Component
public class Polices {

	final byte[] normale = charger("NotoSans-Regular.ttf");

	final byte[] grasse = charger("NotoSans-Bold.ttf");

	private final CmapLookup caracteres;

	Polices() throws IOException {
		try (TrueTypeFont police = new TTFParser().parse(new RandomAccessReadBuffer(grasse))) {
			caracteres = police.getUnicodeCmapLookup();
		}
	}

	/** Faux si un caractère, un emoji par exemple, ne peut pas être imprimé sur l'acte. */
	public boolean peutEcrire(String texte) {
		// Les noms sont aussi écrits en majuscules
		return texte == null || (texte + texte.toUpperCase(Locale.FRENCH)).codePoints()
			.allMatch(c -> caracteres.getGlyphId(c) != 0);
	}

	private static byte[] charger(String nom) throws IOException {
		return new ClassPathResource("polices/" + nom).getContentAsByteArray();
	}

}
