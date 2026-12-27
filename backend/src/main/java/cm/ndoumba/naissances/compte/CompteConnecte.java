package cm.ndoumba.naissances.compte;

import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;

/** Compte gardé en session. Son « username » est l'identifiant du compte, pas son e-mail. */
public class CompteConnecte extends User {

	private static final long serialVersionUID = 1L;

	public CompteConnecte(Utilisateur u) {
		super(u.getId().toString(), u.getMotDePasseHash(), u.isActif(), true, true, !u.estBloque(), droits(u));
	}

	// Avec un mot de passe provisoire, le compte n'a encore aucun rôle : il peut seulement le changer
	private static List<GrantedAuthority> droits(Utilisateur u) {
		return u.isMotDePasseProvisoire() ? AuthorityUtils.NO_AUTHORITIES
				: AuthorityUtils.createAuthorityList("ROLE_" + u.getRole());
	}

	public long getId() {
		return Long.parseLong(getUsername());
	}

}
