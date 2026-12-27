package cm.ndoumba.naissances;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/** Démarre toute l'application sur un vrai PostgreSQL, partagé entre les classes de test. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Import(TestcontainersConfiguration.class)
// Spring Boot coupe l'export des métriques pendant les tests, on le rétablit pour pouvoir le vérifier
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
		properties = { "management.server.port=0", "management.prometheus.metrics.export.enabled=true",
				"app.stockage.dossier=target/pieces-test", "app.admin.email=admin@exemple.test", "app.admin.mot-de-passe=" + IntegrationTest.MOT_DE_PASSE_ADMIN })
@interface IntegrationTest {

	String MOT_DE_PASSE_ADMIN = "provisoire-de-test";

}
