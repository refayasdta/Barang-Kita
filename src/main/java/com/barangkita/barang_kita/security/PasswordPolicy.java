package com.barangkita.barang_kita.security;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

public final class PasswordPolicy {

    public static final int MIN_LENGTH = 8;
    public static final int MAX_BYTES = 72;

    private static final Pattern UPPERCASE = Pattern.compile("[A-Z]");
    private static final Pattern LOWERCASE = Pattern.compile("[a-z]");
    private static final Pattern DIGIT = Pattern.compile("[0-9]");
    private static final Pattern SPECIAL = Pattern.compile("[^A-Za-z0-9\\s]");
    private static final Pattern WHITESPACE = Pattern.compile("\\s");

    private PasswordPolicy() {
    }

    public static ValidationResult validate(String password) {
        if (password == null || password.isEmpty()) {
            return new ValidationResult(List.of("Password tidak boleh kosong."));
        }

        List<String> violations = new ArrayList<>();

        if (password.length() < MIN_LENGTH) {
            violations.add("minimal " + MIN_LENGTH + " karakter");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            violations.add("maksimal " + MAX_BYTES + " karakter");
        }
        if (!UPPERCASE.matcher(password).find()) {
            violations.add("minimal 1 huruf besar (A-Z)");
        }
        if (!LOWERCASE.matcher(password).find()) {
            violations.add("minimal 1 huruf kecil (a-z)");
        }
        if (!DIGIT.matcher(password).find()) {
            violations.add("minimal 1 angka (0-9)");
        }
        if (!SPECIAL.matcher(password).find()) {
            violations.add("minimal 1 karakter spesial (contoh: !@#$%)");
        }
        if (WHITESPACE.matcher(password).find()) {
            violations.add("tidak boleh mengandung spasi");
        }

        return new ValidationResult(violations);
    }

    public record ValidationResult(List<String> violations) {
        public ValidationResult {
            violations = Collections.unmodifiableList(new ArrayList<>(violations));
        }

        public boolean isValid() {
            return violations.isEmpty();
        }

        public String getMessage() {
            if (isValid()) {
                return "";
            }
            if (violations.size() == 1 && violations.get(0).startsWith("Password ")) {
                return violations.get(0);
            }
            return "Password belum memenuhi syarat: " + String.join(", ", violations) + ".";
        }
    }
}
