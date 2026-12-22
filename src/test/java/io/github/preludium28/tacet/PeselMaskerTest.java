package io.github.preludium28.tacet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** All numbers are samples or generated. Never paste real PESEL numbers here. */
class PeselMaskerTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "Błąd: customer 44051401359         | Błąd: customer [PESEL]",
            "pesel=44051401359;status=ERR       | pesel=[PESEL];status=ERR",
            "{\"pesel\":\"44051401359\"}        | {\"pesel\":\"[PESEL]\"}",
            "PESEL44051401359                   | PESEL[PESEL]",
            "44051401359,44051401359            | [PESEL],[PESEL]",
    })
    void masksPeselInText(String input, String expected) {
        assertEquals(expected, PeselMasker.mask(input));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "plain log line without numbers",
            "wrong checksum 44051401358",
            "31 February 1944: 44023101353",
            "month 13: 44131401350",
            "phone 48881234567",
            "too short 4405140135",
            "PESEL at the start of a longer number 44051401359000",
            "PESEL at the end of a longer number 00044051401359",
            "account PL61109010140000071219812874",
    })
    void leavesOtherTextUnchanged(String input) {
        assertEquals(input, PeselMasker.mask(input));
    }

    @Test
    void returnsNullForNull() {
        assertNull(PeselMasker.mask(null));
    }

    @Test
    void masksEveryBirthDateFrom1900To2099() {
        for (LocalDate date = LocalDate.of(1900, 1, 1); date.getYear() < 2100; date = date.plusDays(1)) {
            String pesel = peselFor(date);
            assertEquals("[PESEL]", PeselMasker.mask(pesel), () -> "not detected: " + pesel);
        }
    }

    @Test
    void masksFewerThanOnePercentOfRandomElevenDigitNumbers() {
        Random random = new Random(1);
        int total = 1_000_000;
        int masked = 0;
        for (int i = 0; i < total; i++) {
            String number = String.format("%011d", random.nextLong(100_000_000_000L));
            if (!PeselMasker.mask(number).equals(number)) {
                masked++;
            }
        }
        System.out.printf("Random 11-digit numbers: masked %d of %d%n", masked, total);
        assertTrue(masked < total / 100);
    }

    private static String peselFor(LocalDate date) {
        int month = date.getMonthValue() + (date.getYear() >= 2000 ? 20 : 0);
        String base = String.format("%02d%02d%02d1234", date.getYear() % 100, month, date.getDayOfMonth());
        String weights = "1379137913";
        int sum = 0;
        for (int i = 0; i < 10; i++) {
            sum += (base.charAt(i) - '0') * (weights.charAt(i) - '0');
        }
        return base + (10 - sum % 10) % 10;
    }
}
