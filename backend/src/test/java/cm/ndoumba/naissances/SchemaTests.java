package cm.ndoumba.naissances;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/** La base protège elle-même les règles essentielles, même si le code Java se trompe. */
@IntegrationTest
@Transactional
class SchemaTests {

	@Autowired
	JdbcTemplate jdbc;

	long agent;

	long officier;

	long declaration;

	@BeforeEach
	void donnees() {
		agent = utilisateur("agent@exemple.test", "AGENT");
		officier = utilisateur("officier@exemple.test", "OFFICIER");
		declaration = brouillon("D-TEST-1");
	}

	@Test
	void unBrouillonPeutEtreIncompletMaisPasUneDeclarationSoumise() {
		assertThatThrownBy(() -> jdbc.update("UPDATE declaration SET statut = 'SOUMISE' WHERE id = ?", declaration))
			.hasMessageContaining("declaration_complete");
	}

	@Test
	void uneDeclarationCompletePeutEtreSoumise() {
		assertThatCode(() -> jdbc.update("""
				UPDATE declaration SET statut = 'SOUMISE', soumise_le = now(), declarant_nom = 'Test',
				declarant_qualite = 'MERE', declarant_telephone = '600000000', enfant_nom = 'Test',
				enfant_prenoms = 'Enfant', enfant_sexe = 'F', date_naissance = '2026-12-20', heure_naissance = '06:30',
				lieu_naissance = 'Ndoumba', pere_declare = FALSE WHERE id = ?""", declaration))
			.doesNotThrowAnyException();
	}

	@Test
	void uneDeclarationNAQuUneSeuleMere() {
		String sql = "INSERT INTO parent (declaration_id, type) VALUES (?, 'MERE')";
		jdbc.update(sql, declaration);
		assertThatThrownBy(() -> jdbc.update(sql, declaration)).hasMessageContaining("parent_type_unique");
	}

	@Test
	void lEmailEstUniqueSansTenirCompteDesMajuscules() {
		assertThatThrownBy(() -> utilisateur("AGENT@exemple.test", "PARENT"))
			.hasMessageContaining("utilisateur_email_unique");
	}

	@Test
	void unActeExigeDeuxSignatairesDifferents() {
		assertThatThrownBy(() -> acte(declaration, 1, officier)).hasMessageContaining("acte_deux_signataires");
	}

	@Test
	void unNumeroDActeNeSertQuUneFoisParAnnee() {
		acte(declaration, 1, agent);
		long autre = brouillon("D-TEST-2");
		assertThatThrownBy(() -> acte(autre, 1, agent)).hasMessageContaining("acte_numero_unique");
	}

	@ParameterizedTest
	@ValueSource(strings = { "UPDATE acte_naissance SET numero_ordre = 2", "DELETE FROM acte_naissance",
			"UPDATE historique SET commentaire = 'x'", "DELETE FROM historique" })
	void lesActesEtLHistoriqueSontEnAjoutSeul(String sql) {
		acte(declaration, 1, agent);
		historique("SOUMISE", null);
		assertThatThrownBy(() -> jdbc.update(sql)).hasMessageContaining("ajout seul");
	}

	@ParameterizedTest
	@ValueSource(strings = { "A_CORRIGER", "REJETEE" })
	void unMotifEstObligatoirePourCorrigerOuRejeter(String statut) {
		assertThat(historique(statut, "Date différente")).isEqualTo(1);
		assertThatThrownBy(() -> historique(statut, "  ")).hasMessageContaining("historique_motif_obligatoire");
	}

	private long utilisateur(String email, String role) {
		return jdbc.queryForObject("""
				INSERT INTO utilisateur (nom, prenoms, email, mot_de_passe_hash, role)
				VALUES ('Test', 'Test', ?, 'x', ?) RETURNING id""", Long.class, email, role);
	}

	private long brouillon(String reference) {
		return jdbc.queryForObject(
				"INSERT INTO declaration (reference, canal, saisie_par_id) VALUES (?, 'EN_LIGNE', ?) RETURNING id",
				Long.class, reference, agent);
	}

	private void acte(long declarationId, int numero, long secretaire) {
		jdbc.update("""
				INSERT INTO acte_naissance (declaration_id, annee, numero_ordre, secretaire_id, secretaire_signe_le,
				officier_id, officier_signe_le, etabli_le, contenu, jeton_verification, pdf_cle_stockage, pdf_sha256)
				VALUES (?, 1900, ?, ?, now(), ?, now(), current_date, '{}', ?, 'cle', 'hash')""", declarationId, numero,
				secretaire, officier, "jeton-" + declarationId);
	}

	private int historique(String statut, String commentaire) {
		return jdbc.update(
				"INSERT INTO historique (declaration_id, utilisateur_id, nouveau_statut, commentaire) VALUES (?, ?, ?, ?)",
				declaration, agent, statut, commentaire);
	}

}
