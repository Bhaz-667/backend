package com.kalos.backend.util;

public final class PhoneNumberUtils {

    private static final String TOGO_COUNTRY_CODE = "228";
    private static final int TOGO_NATIONAL_LENGTH = 8;

    private PhoneNumberUtils() {
    }

    /** "+22890123456" -> "90123456" : format attendu par PayDunya (numéro sans indicatif pays). */
    public static String toLocalTogoNumber(String phoneNumber) {
        String digits = phoneNumber.replaceAll("\\D", "");
        return digits.length() > TOGO_NATIONAL_LENGTH && digits.startsWith(TOGO_COUNTRY_CODE)
                ? digits.substring(TOGO_COUNTRY_CODE.length()) : digits;
    }
}