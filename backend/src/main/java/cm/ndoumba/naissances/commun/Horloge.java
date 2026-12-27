package cm.ndoumba.naissances.commun;

import java.time.LocalDate;
import java.time.ZoneId;

/** L'heure légale est celle du Cameroun, quel que soit le fuseau du serveur. */
public final class Horloge {

	public static final ZoneId CAMEROUN = ZoneId.of("Africa/Douala");

	private Horloge() {
	}

	public static LocalDate aujourdhui() {
		return LocalDate.now(CAMEROUN);
	}

}
