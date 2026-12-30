package cm.ndoumba.naissances.declaration;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Activité de la mairie, pour Prometheus. Aucune donnée personnelle, seulement des nombres. */
@Component
class Metriques {

	private final MeterRegistry registre;

	Metriques(MeterRegistry registre) {
		this.registre = registre;
		// Créés à zéro dès le départ : Prometheus voit ainsi la toute première action
		for (Action action : Action.values()) {
			compteur(action);
		}
	}

	/** Compte seulement ce que la base a confirmé. À appeler dans une transaction. */
	void compter(Action action) {
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCommit() {
				compteur(action).increment();
			}
		});
	}

	private Counter compteur(Action action) {
		return Counter.builder("naissances.actions")
			.description("Actions réussies sur les déclarations")
			.tag("action", action.name())
			.register(registre);
	}

}
