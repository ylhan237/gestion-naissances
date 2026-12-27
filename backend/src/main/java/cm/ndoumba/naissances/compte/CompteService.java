package cm.ndoumba.naissances.compte;

import java.security.SecureRandom;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.stereotype.Service;

import cm.ndoumba.naissances.commun.Recherche;
import cm.ndoumba.naissances.commun.RegleException;

@Service
class CompteService {

	// Sans 0, O, 1, l ni I, faciles à confondre quand on recopie
	private static final String CARACTERES = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";

	private static final int PAR_PAGE = 20;

	private final UtilisateurRepository utilisateurs;

	private final PasswordEncoder encodeur;

	private final FindByIndexNameSessionRepository<?> sessions;

	private final SecureRandom hasard = new SecureRandom();

	CompteService(UtilisateurRepository utilisateurs, PasswordEncoder encodeur,
			FindByIndexNameSessionRepository<?> sessions) {
		this.utilisateurs = utilisateurs;
		this.encodeur = encodeur;
		this.sessions = sessions;
	}

	Utilisateur creer(Utilisateur utilisateur, String motDePasse, boolean provisoire) {
		utilisateur.definirMotDePasse(encodeur.encode(motDePasse), provisoire);
		try {
			return utilisateurs.saveAndFlush(utilisateur);
		}
		catch (DataIntegrityViolationException e) {
			// L'index unique de la base tranche, même si deux inscriptions arrivent en même temps
			if (utilisateurs.findByEmail(utilisateur.getEmail()).isPresent()) {
				throw new RegleException(HttpStatus.CONFLICT, "EMAIL_DEJA_UTILISE", "Un compte existe déjà avec cet e-mail");
			}
			throw e;
		}
	}

	Utilisateur trouver(long id) {
		return utilisateurs.findById(id)
			.orElseThrow(() -> new RegleException(HttpStatus.NOT_FOUND, "COMPTE_INTROUVABLE", "Compte introuvable"));
	}

	Page<Utilisateur> lister(String recherche, int page) {
		return utilisateurs.chercher(Recherche.motif(recherche), PageRequest.of(page, PAR_PAGE, Sort.by("nom", "prenoms", "id")));
	}

	Utilisateur modifierAcces(long id, Role role, boolean actif, long auteur) {
		var utilisateur = trouverUnAutre(id, auteur);
		utilisateur.modifierAcces(role, actif);
		return enregistrerEtDeconnecter(utilisateur);
	}

	void changerMotDePasse(long id, String actuel, String nouveau) {
		var utilisateur = trouver(id);
		if (!encodeur.matches(actuel, utilisateur.getMotDePasseHash())) {
			throw new RegleException(HttpStatus.BAD_REQUEST, "MOT_DE_PASSE_ACTUEL_FAUX", "Mot de passe actuel incorrect");
		}
		if (actuel.equals(nouveau)) {
			throw new RegleException(HttpStatus.BAD_REQUEST, "MOT_DE_PASSE_IDENTIQUE", "Le nouveau mot de passe doit être différent");
		}
		utilisateur.definirMotDePasse(encodeur.encode(nouveau), false);
		enregistrerEtDeconnecter(utilisateur);
	}

	String reinitialiserMotDePasse(long id, long auteur) {
		var utilisateur = trouverUnAutre(id, auteur);
		String provisoire = genererMotDePasse();
		utilisateur.definirMotDePasse(encodeur.encode(provisoire), true);
		enregistrerEtDeconnecter(utilisateur);
		return provisoire;
	}

	String genererMotDePasse() {
		var motDePasse = new StringBuilder();
		hasard.ints(16, 0, CARACTERES.length()).forEach(i -> motDePasse.append(CARACTERES.charAt(i)));
		return motDePasse.toString();
	}

	// Un administrateur ne touche pas à son propre accès : il pourrait se retrouver enfermé dehors
	private Utilisateur trouverUnAutre(long id, long auteur) {
		if (id == auteur) {
			throw new RegleException(HttpStatus.CONFLICT, "PROPRE_COMPTE", "Un administrateur ne peut pas modifier son propre accès");
		}
		return trouver(id);
	}

	// Une session garde le rôle du moment de la connexion : on la ferme pour que le changement soit immédiat
	private Utilisateur enregistrerEtDeconnecter(Utilisateur utilisateur) {
		var enregistre = utilisateurs.saveAndFlush(utilisateur);
		sessions.findByPrincipalName(enregistre.getId().toString()).keySet().forEach(sessions::deleteById);
		return enregistre;
	}

}
