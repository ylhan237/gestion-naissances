package cm.ndoumba.naissances.compte;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.nio.charset.StandardCharsets;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

/** 12 caractères au moins, et 72 octets au plus car BCrypt ne lit pas au-delà. */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = MotDePasse.Validateur.class)
public @interface MotDePasse {

	String message() default "12 caractères au minimum, 72 octets au maximum";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};

	class Validateur implements ConstraintValidator<MotDePasse, String> {

		@Override
		public boolean isValid(String valeur, ConstraintValidatorContext contexte) {
			return valeur != null && !valeur.isBlank() && valeur.length() >= 12
					&& valeur.getBytes(StandardCharsets.UTF_8).length <= 72;
		}

	}

}
