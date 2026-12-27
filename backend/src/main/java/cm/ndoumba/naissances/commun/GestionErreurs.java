package cm.ndoumba.naissances.commun;

import java.util.TreeMap;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Toutes les erreurs de l'API suivent le format standard « problem detail » (RFC 9457). */
@RestControllerAdvice
class GestionErreurs extends ResponseEntityExceptionHandler {

	@ExceptionHandler
	ProblemDetail regle(RegleException e) {
		var probleme = ProblemDetail.forStatusAndDetail(e.getStatut(), e.getMessage());
		probleme.setProperty("code", e.getCode());
		if (!e.getChamps().isEmpty()) {
			probleme.setProperty("champs", e.getChamps());
		}
		return probleme;
	}

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e,
			HttpHeaders headers, HttpStatusCode statut, WebRequest requete) {
		var champs = new TreeMap<String, String>();
		e.getFieldErrors().forEach(erreur -> champs.putIfAbsent(erreur.getField(), erreur.getDefaultMessage()));
		var probleme = ProblemDetail.forStatusAndDetail(statut, "Certains champs sont invalides");
		probleme.setProperty("code", "CHAMPS_INVALIDES");
		probleme.setProperty("champs", champs);
		return handleExceptionInternal(e, probleme, headers, statut, requete);
	}

}
