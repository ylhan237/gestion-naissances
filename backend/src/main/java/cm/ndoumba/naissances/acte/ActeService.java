package cm.ndoumba.naissances.acte;

import java.security.SecureRandom;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import cm.ndoumba.naissances.commun.Horloge;
import cm.ndoumba.naissances.commun.RegleException;
import cm.ndoumba.naissances.declaration.Contenu;
import cm.ndoumba.naissances.stockage.Fichiers;

@Service
@EnableConfigurationProperties(Mairie.class)
public class ActeService {

	// 16 caractères parmi 32 : 80 bits, impossible à deviner
	private static final String CARACTERES = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

	record Document(String numero, byte[] contenu) {
	}

	private final ActeRepository actes;

	private final ActePdf pdf;

	private final Polices polices;

	private final Fichiers fichiers;

	private final JsonMapper json;

	private final Mairie mairie;

	private final String urlPublique;

	private final SecureRandom hasard = new SecureRandom();

	ActeService(ActeRepository actes, ActePdf pdf, Polices polices, Fichiers fichiers, JsonMapper json, Mairie mairie,
			@Value("${app.url-publique}") String urlPublique) {
		this.actes = actes;
		this.pdf = pdf;
		this.polices = polices;
		this.fichiers = fichiers;
		this.json = json;
		this.mairie = mairie;
		this.urlPublique = urlPublique.replaceAll("/+$", "");
	}

	/**
	 * Numéro, PDF et enregistrement. Toujours dans la transaction qui valide la déclaration : tout réussit, ou rien
	 * n'est gardé.
	 */
	@Transactional(propagation = Propagation.MANDATORY)
	public void etablir(long declarationId, String reference, Contenu declaration, Signataire secretaire,
			Signataire officier) {
		if (secretaire.id() == officier.id()) {
			throw new RegleException(HttpStatus.CONFLICT, "MEME_SIGNATAIRE",
					"Le secrétaire et l'officier doivent être deux personnes différentes");
		}
		if (!polices.peutEcrire(secretaire.nom()) || !polices.peutEcrire(officier.nom())) {
			throw new RegleException(HttpStatus.CONFLICT, "NOM_NON_IMPRIMABLE",
					"Le nom d'un signataire contient un caractère impossible à imprimer");
		}
		var aujourdhui = Horloge.aujourdhui();
		int annee = aujourdhui.getYear();
		int ordre = actes.numeroSuivant(annee);
		var acte = new ContenuActe("%d/%04d".formatted(annee, ordre), aujourdhui, reference, mairie, declaration,
				secretaire, officier);
		String code = nouveauCode();
		String cle = "actes/" + annee + "/" + UUID.randomUUID() + ".pdf";
		String sha256 = fichiers.enregistrer(cle, pdf.dessiner(acte, code, urlPublique + "/verification/" + code));
		actes.ajouter(declarationId, annee, ordre, acte, json.writeValueAsString(acte), code, cle, sha256);
	}

	public Optional<ActeVue> deLaDeclaration(long declarationId) {
		return actes.deLaDeclaration(declarationId);
	}

	Optional<ActeVue> verifier(String code) {
		return actes.parCode(code.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT));
	}

	Document telecharger(long id) {
		var acte = actes.pdf(id)
			.orElseThrow(() -> new RegleException(HttpStatus.NOT_FOUND, "ACTE_INTROUVABLE", "Acte introuvable"));
		return new Document(acte.numero(), fichiers.lire(acte.cle(), acte.sha256()));
	}

	private String nouveauCode() {
		var code = new StringBuilder();
		hasard.ints(16, 0, CARACTERES.length()).forEach(i -> code.append(CARACTERES.charAt(i)));
		return code.toString();
	}

}
