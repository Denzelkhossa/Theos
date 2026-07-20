package com.theoslms.app.core.business;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public final class CertificateCodeGenerator {
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private CertificateCodeGenerator() {}

    public static String generate() {
        StringBuilder random = new StringBuilder();
        for (int i = 0; i < 8; i++) random.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        return "THEOS-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-" + random;
    }
}
