package com.company.hcm.common.util;

public final class MaskingUtil {

    private MaskingUtil() {}

    public static String maskAccount(String accountNumber) {
        if (accountNumber == null || accountNumber.isBlank()) {
            return null;
        }
        String clean = accountNumber.trim();
        if (clean.length() <= 4) {
            return "••••";
        }
        return "•••• " + clean.substring(clean.length() - 4);
    }

    public static String maskPan(String pan) {
        if (pan == null || pan.isBlank()) {
            return null;
        }
        String clean = pan.trim();
        if (clean.length() < 4) {
            return "XXXX";
        }
        return "XXXXXX" + clean.substring(clean.length() - 4);
    }

    public static String maskAadhaar(String aadhaar) {
        if (aadhaar == null || aadhaar.isBlank()) {
            return null;
        }
        String digits = aadhaar.replaceAll("[^0-9]", "");
        if (digits.length() < 4) {
            return "XXXX-XXXX-XXXX";
        }
        return "XXXX-XXXX-" + digits.substring(digits.length() - 4);
    }
}
