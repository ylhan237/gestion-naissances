package cm.ndoumba.naissances;

import org.springframework.boot.SpringApplication;

public class TestNaissancesApplication {

	public static void main(String[] args) {
		SpringApplication.from(NaissancesApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
