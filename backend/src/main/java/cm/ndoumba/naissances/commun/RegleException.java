package cm.ndoumba.naissances.commun;

import java.util.Map;

import org.springframework.http.HttpStatus;

/** Refus d'une règle métier. Le site traduit le code en français ou en anglais. */
public class RegleException extends RuntimeException {

	private final HttpStatus statut;

	private final String code;

	private final Map<String, String> champs;

	public RegleException(HttpStatus statut, String code, String message) {
		this(statut, code, message, Map.of());
	}

	public RegleException(HttpStatus statut, String code, String message, Map<String, String> champs) {
		super(message);
		this.statut = statut;
		this.code = code;
		this.champs = champs;
	}

	public HttpStatus getStatut() {
		return statut;
	}

	public String getCode() {
		return code;
	}

	public Map<String, String> getChamps() {
		return champs;
	}

}
