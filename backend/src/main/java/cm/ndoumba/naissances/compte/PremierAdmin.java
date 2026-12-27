package cm.ndoumba.naissances.compte;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Crée le tout premier administrateur, avec un mot de passe à changer dès la première connexion. */
@Component
class PremierAdmin implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(PremierAdmin.class);

	private final JdbcTemplate jdbc;

	private final PasswordEncoder encodeur;

	private final String email;

	private final String motDePasse;

	PremierAdmin(JdbcTemplate jdbc, PasswordEncoder encodeur, @Value("${app.admin.email}") String email,
			@Value("${app.admin.mot-de-passe}") String motDePasse) {
		this.jdbc = jdbc;
		this.encodeur = encodeur;
		this.email = email;
		this.motDePasse = motDePasse;
	}

	@Override
	public void run(ApplicationArguments args) {
		if (jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM utilisateur WHERE role = 'ADMIN')", Boolean.class)) {
			return;
		}
		if (email.isBlank() || motDePasse.isBlank()) {
			log.warn("Aucun administrateur : renseigner ADMIN_EMAIL et ADMIN_PASSWORD, puis redémarrer");
			return;
		}
		if (!new MotDePasse.Validateur().isValid(motDePasse, null)) {
			throw new IllegalStateException("ADMIN_PASSWORD : 12 caractères au minimum, 72 octets au maximum");
		}
		// ON CONFLICT : si plusieurs pods démarrent ensemble, un seul crée le compte
		int crees = jdbc.update("""
				INSERT INTO utilisateur (nom, prenoms, email, mot_de_passe_hash, mot_de_passe_provisoire, role)
				VALUES ('Administrateur', 'Initial', ?, ?, TRUE, 'ADMIN') ON CONFLICT DO NOTHING""",
				Utilisateur.normaliserEmail(email), encodeur.encode(motDePasse));
		if (crees == 1) {
			log.info("Premier administrateur créé");
		}
		else {
			log.warn("Premier administrateur non créé : son e-mail est déjà celui d'un autre compte");
		}
	}

}
