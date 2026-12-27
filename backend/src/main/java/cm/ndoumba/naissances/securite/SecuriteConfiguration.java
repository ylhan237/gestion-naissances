package cm.ndoumba.naissances.securite;

import cm.ndoumba.naissances.compte.CompteConnecte;
import cm.ndoumba.naissances.compte.Utilisateur;
import cm.ndoumba.naissances.compte.UtilisateurRepository;
import jakarta.servlet.DispatcherType;

import org.springframework.boot.security.autoconfigure.actuate.web.servlet.EndpointRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.CsrfConfigurer;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;

@Configuration(proxyBeanMethods = false)
class SecuriteConfiguration {

	/** Sondes et métriques : sans connexion, car elles ne répondent que sur le port de gestion. */
	@Bean
	@Order(1)
	SecurityFilterChain exploitation(HttpSecurity http) throws Exception {
		return http.securityMatcher(EndpointRequest.toAnyEndpoint())
			.authorizeHttpRequests(acces -> acces.anyRequest().permitAll())
			.build();
	}

	@Bean
	@Order(2)
	SecurityFilterChain api(HttpSecurity http) throws Exception {
		return http
			.authorizeHttpRequests(acces -> acces
				.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
				.requestMatchers(HttpMethod.POST, "/api/auth/inscription").permitAll()
				.requestMatchers(HttpMethod.GET, "/api/verification/*").permitAll()
				.requestMatchers("/api/auth/**").authenticated()
				.requestMatchers("/api/admin/**").hasRole("ADMIN")
				.requestMatchers("/api/declarations/**").hasAnyRole("PARENT", "AGENT", "OFFICIER")
				.requestMatchers("/api/actes/**").hasAnyRole("AGENT", "OFFICIER")
				// Tout ce qui n'est pas prévu est refusé
				.anyRequest().denyAll())
			.formLogin(connexion -> connexion.loginProcessingUrl("/api/auth/connexion")
				.usernameParameter("email")
				.passwordParameter("motDePasse")
				.successHandler((requete, reponse, compte) -> reponse.setStatus(HttpStatus.NO_CONTENT.value()))
				// Même réponse pour un e-mail inconnu, un mauvais mot de passe ou un compte bloqué ou désactivé
				.failureHandler((requete, reponse, erreur) -> reponse.setStatus(HttpStatus.UNAUTHORIZED.value())))
			.logout(deconnexion -> deconnexion.logoutUrl("/api/auth/deconnexion")
				.deleteCookies("SESSION")
				.logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
			.exceptionHandling(erreurs -> erreurs
				.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
			// Jeton CSRF dans le cookie XSRF-TOKEN, que React renvoie dans l'en-tête X-XSRF-TOKEN
			.csrf(CsrfConfigurer::spa)
			// Sans cela, chaque visiteur non connecté créerait une session en base
			.requestCache(cache -> cache.disable())
			.build();
	}

	@Bean
	UserDetailsService comptes(UtilisateurRepository utilisateurs) {
		return email -> utilisateurs.findByEmail(Utilisateur.normaliserEmail(email))
			.map(CompteConnecte::new)
			.orElseThrow(() -> new UsernameNotFoundException("Compte inconnu"));
	}

	@Bean
	PasswordEncoder encodeur() {
		return PasswordEncoderFactories.createDelegatingPasswordEncoder();
	}

}
