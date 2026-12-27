package cm.ndoumba.naissances.commun;

import org.springframework.http.HttpStatus;

/** Refus d'une règle métier. Le site traduit le code en français ou en anglais. */
public class RegleException extends RuntimeException {

	private final HttpStatus statut;

	private final String code;

	public RegleException(HttpStatus statut, String code, String message) {
		super(message);
		this.statut = statut;
		this.code = code;
	}

	public HttpStatus getStatut() {
		return statut;
	}

	public String getCode() {
		return code;
	}

}
