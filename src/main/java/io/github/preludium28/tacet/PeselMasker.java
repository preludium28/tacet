package io.github.preludium28.tacet;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.regex.Pattern;

/** Replaces PESEL numbers (Polish national IDs) in text with {@code [PESEL]}. */
public final class PeselMasker {

    private static final String MASK = "[PESEL]";

    // Exactly 11 digits: part of a longer number, such as a bank account, is not a PESEL.
    private static final Pattern CANDIDATE = Pattern.compile("(?<!\\d)\\d{11}(?!\\d)");

    private static final int[] WEIGHTS = {1, 3, 7, 9, 1, 3, 7, 9, 1, 3};

    private PeselMasker() {
    }

    public static String mask(String text) {
        if (text == null) {
            return null;
        }
        return CANDIDATE.matcher(text)
                .replaceAll(match -> isPesel(match.group()) ? MASK : match.group());
    }

    private static boolean isPesel(String digits) {
        return hasValidChecksum(digits) && hasValidBirthDate(digits);
    }

    private static boolean hasValidChecksum(String digits) {
        int sum = 0;
        for (int i = 0; i < WEIGHTS.length; i++) {
            sum += WEIGHTS[i] * digit(digits, i);
        }
        return (10 - sum % 10) % 10 == digit(digits, 10);
    }

    /**
     * The month encodes the century: 01-12 means 1900-1999, 21-32 means 2000-2099.
     * Other centuries are skipped on purpose: nobody alive has them, and 81-92 (19th century)
     * would match Polish phone numbers starting with 48 88.
     */
    private static boolean hasValidBirthDate(String digits) {
        int encodedMonth = twoDigits(digits, 2);
        int century = encodedMonth > 20 ? 2000 : 1900;
        int month = encodedMonth > 20 ? encodedMonth - 20 : encodedMonth;
        try {
            LocalDate.of(century + twoDigits(digits, 0), month, twoDigits(digits, 4));
            return true;
        } catch (DateTimeException e) {
            return false;
        }
    }

    private static int twoDigits(String digits, int index) {
        return 10 * digit(digits, index) + digit(digits, index + 1);
    }

    private static int digit(String digits, int index) {
        return digits.charAt(index) - '0';
    }
}
