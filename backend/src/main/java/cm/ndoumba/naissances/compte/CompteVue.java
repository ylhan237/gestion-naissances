package cm.ndoumba.naissances.compte;

/** Ce que l'API montre d'un compte. Le hash du mot de passe n'en sort jamais. */
public record CompteVue(Long id, String nom, String prenoms, String email, String telephone, Role role, Langue langue,
		boolean actif, boolean motDePasseProvisoire) {

	static CompteVue de(Utilisateur u) {
		return new CompteVue(u.getId(), u.getNom(), u.getPrenoms(), u.getEmail(), u.getTelephone(), u.getRole(),
				u.getLangue(), u.isActif(), u.isMotDePasseProvisoire());
	}

}
