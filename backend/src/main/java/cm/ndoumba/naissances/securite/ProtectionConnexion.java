package cm.ndoumba.naissances.securite;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;

import cm.ndoumba.naissances.compte.CompteConnecte;
import cm.ndoumba.naissances.compte.Utilisateur;

/** Bloque un compte 15 minutes après 5 mots de passe faux. Le compteur est en base, donc commun à tous les pods. */
@Component
class ProtectionConnexion {

	private static final Logger log = LoggerFactory.getLogger(ProtectionConnexion.class);

	private final JdbcTemplate jdbc;

	ProtectionConnexion(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@EventListener
	void echec(AuthenticationFailureBadCredentialsEvent evenement) {
		// Une seule requête : deux essais simultanés sont bien comptés tous les deux
		jdbc.query("""
				UPDATE utilisateur SET
				    bloque_jusqu_a = CASE WHEN echecs_connexion >= 4 THEN now() + interval '15 minutes' END,
				    echecs_connexion = CASE WHEN echecs_connexion >= 4 THEN 0 ELSE echecs_connexion + 1 END
				WHERE email = ? RETURNING id, bloque_jusqu_a IS NOT NULL AS bloque""", ligne -> {
			if (ligne.getBoolean("bloque")) {
				log.warn("Compte {} bloqué 15 minutes après 5 échecs de connexion", ligne.getLong("id"));
			}
		}, Utilisateur.normaliserEmail(evenement.getAuthentication().getName()));
	}

	@EventListener
	void succes(AuthenticationSuccessEvent evenement) {
		if (evenement.getAuthentication().getPrincipal() instanceof CompteConnecte compte) {
			jdbc.update("""
					UPDATE utilisateur SET echecs_connexion = 0, bloque_jusqu_a = NULL
					WHERE id = ? AND (echecs_connexion > 0 OR bloque_jusqu_a IS NOT NULL)""", compte.getId());
		}
	}

}
