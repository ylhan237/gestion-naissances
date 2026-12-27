package cm.ndoumba.naissances.acte;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DatesEnLettresTests {

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			2026-12-27 | 27/12/2026, vingt-sept décembre deux mille vingt-six
			2000-01-01 | 01/01/2000, premier janvier deux mille
			1981-08-21 | 21/08/1981, vingt et un août mille neuf cent quatre-vingt-un
			1971-02-11 | 11/02/1971, onze février mille neuf cent soixante et onze
			1980-06-30 | 30/06/1980, trente juin mille neuf cent quatre-vingt
			1900-03-31 | 31/03/1900, trente et un mars mille neuf cent
			1977-07-16 | 16/07/1977, seize juillet mille neuf cent soixante-dix-sept
			1991-05-17 | 17/05/1991, dix-sept mai mille neuf cent quatre-vingt-onze
			""")
	void uneDateEstRepriseEnLettres(LocalDate date, String attendu) {
		assertThat(DatesEnLettres.ecrire(date)).isEqualTo(attendu);
	}

}
