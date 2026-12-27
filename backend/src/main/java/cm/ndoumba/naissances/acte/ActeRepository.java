package cm.ndoumba.naissances.acte;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** En SQL direct : un acte s'ajoute et se lit, il ne se modifie jamais. */
@Repository
class ActeRepository {

	private static final String VUE = "SELECT id, contenu ->> 'numero' AS numero, etabli_le FROM acte_naissance ";

	private static final String FILTRE = """
			WHERE contenu ->> 'numero' = :exact
			OR concat_ws(' ', contenu #>> '{declaration,enfant,nom}', contenu #>> '{declaration,enfant,prenoms}')
			ILIKE :motif""";

	record Ligne(long id, String numero, LocalDate etabliLe, String enfantNom, String enfantPrenoms,
			LocalDate enfantDateNaissance) {
	}

	record Pdf(String numero, String cle, String sha256) {
	}

	private final JdbcClient jdbc;

	ActeRepository(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	/**
	 * Numéro suivant du registre. La ligne reste verrouillée jusqu'à la fin de la transaction : deux officiers
	 * passent l'un après l'autre, et un échec rend le numéro.
	 */
	int numeroSuivant(int annee) {
		return jdbc.sql("""
				INSERT INTO compteur_acte (annee, dernier_numero) VALUES (?, 1)
				ON CONFLICT (annee) DO UPDATE SET dernier_numero = compteur_acte.dernier_numero + 1
				RETURNING dernier_numero""").param(annee).query(Integer.class).single();
	}

	long ajouter(long declarationId, int annee, int numeroOrdre, ContenuActe acte, String json, String code, String cle,
			String sha256) {
		return jdbc.sql("""
				INSERT INTO acte_naissance (declaration_id, annee, numero_ordre, secretaire_id, secretaire_signe_le,
				officier_id, officier_signe_le, etabli_le, contenu, jeton_verification, pdf_cle_stockage, pdf_sha256)
				VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?::jsonb, ?, ?, ?) RETURNING id""")
			.params(declarationId, annee, numeroOrdre, acte.secretaire().id(), utc(acte.secretaire().signeLe()),
					acte.officier().id(), utc(acte.officier().signeLe()), acte.etabliLe(), json, code, cle, sha256)
			.query(Long.class)
			.single();
	}

	Optional<ActeVue> deLaDeclaration(long declarationId) {
		return jdbc.sql(VUE + "WHERE declaration_id = ?").param(declarationId).query(ActeVue.class).optional();
	}

	Optional<ActeVue> parCode(String code) {
		return jdbc.sql(VUE + "WHERE jeton_verification = ?").param(code).query(ActeVue.class).optional();
	}

	Optional<Pdf> pdf(long id) {
		return jdbc.sql("""
				SELECT contenu ->> 'numero' AS numero, pdf_cle_stockage AS cle, pdf_sha256 AS sha256
				FROM acte_naissance WHERE id = ?""").param(id).query(Pdf.class).optional();
	}

	List<Ligne> chercher(String texte, int limite, long debut) {
		return jdbc.sql("""
				SELECT id, contenu ->> 'numero' AS numero, etabli_le,
				contenu #>> '{declaration,enfant,nom}' AS enfant_nom,
				contenu #>> '{declaration,enfant,prenoms}' AS enfant_prenoms,
				(contenu #>> '{declaration,enfant,dateNaissance}')::date AS enfant_date_naissance
				FROM acte_naissance\s""" + FILTRE + " ORDER BY annee DESC, numero_ordre DESC LIMIT :limite OFFSET :debut")
			.param("exact", texte)
			.param("motif", motif(texte))
			.param("limite", limite)
			.param("debut", debut)
			.query(Ligne.class)
			.list();
	}

	long compter(String texte) {
		return jdbc.sql("SELECT count(*) FROM acte_naissance " + FILTRE)
			.param("exact", texte)
			.param("motif", motif(texte))
			.query(Long.class)
			.single();
	}

	// « % » et « _ » tapés par l'agent sont cherchés tels quels
	private static String motif(String texte) {
		return "%" + texte.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
	}

	private static Object utc(Instant instant) {
		return instant.atOffset(ZoneOffset.UTC);
	}

}
