package NE.JAVA.util;

public final class FieldValidationMessages {

    private FieldValidationMessages() {
    }

    public static String nationalId(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        if (value.matches(".*[A-Za-z].*")) {
            return "National ID must not contain letters";
        }
        if (!value.matches("\\d+")) {
            return "National ID must contain digits only";
        }
        if (value.length() != 16) {
            return "National ID must be exactly 16 digits";
        }
        return null;
    }

    public static String rwandaPhone(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        if (value.matches(".*[A-Za-z].*")) {
            return "Phone number must not contain letters";
        }
        if (!value.matches("\\d+")) {
            return "Phone number must contain digits only";
        }
        if (!value.startsWith("07")) {
            return "Phone number must start with 07";
        }
        if (value.length() != 10) {
            return "Phone number must be exactly 10 digits";
        }
        if (!value.matches(ValidationPatterns.RWANDA_PHONE)) {
            return "Phone number must start with 072, 073, 078, or 079";
        }
        return null;
    }

    public static String password(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        if (value.length() < 8) {
            return "Password must be at least 8 characters";
        }
        if (value.length() > 100) {
            return "Password must not exceed 100 characters";
        }
        if (!value.matches(".*[a-z].*")) {
            return "Password must contain a lowercase letter";
        }
        if (!value.matches(".*[A-Z].*")) {
            return "Password must contain an uppercase letter";
        }
        if (!value.matches(".*\\d.*")) {
            return "Password must contain a digit";
        }
        if (!value.matches(".*[@#$!%*?&].*")) {
            return "Password must contain a special character (@ # $ ! % * ? &)";
        }
        return null;
    }

    public static String otpCode(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        if (value.matches(".*[A-Za-z].*")) {
            return "OTP must not contain letters";
        }
        if (!value.matches("\\d+")) {
            return "OTP must contain digits only";
        }
        if (value.length() != 6) {
            return "OTP must be exactly 6 digits";
        }
        return null;
    }

    public static String meterNumber(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        if (!value.matches(ValidationPatterns.METER_NUMBER)) {
            if (!value.matches("^(WM|EM)-.*")) {
                return "Meter number must start with WM- or EM-";
            }
            if (value.matches(".*[A-Za-z].*") && !value.matches("^(WM|EM)-[0-9]+$")) {
                return "Meter number must not contain letters after the prefix";
            }
            return "Meter number must match format WM-10001 or EM-10001";
        }
        return null;
    }

    public static String dateOfBirthParseError(String rawMessage) {
        if (rawMessage == null) {
            return "Invalid date format. Use YYYY-MM-DD (example: 2003-05-15)";
        }
        if (rawMessage.contains("Invalid value for MonthOfYear")) {
            return extractDetail(rawMessage,
                    "Invalid month in date of birth. Month must be between 1 and 12",
                    "MonthOfYear");
        }
        if (rawMessage.contains("Invalid value for DayOfMonth")) {
            return extractDetail(rawMessage,
                    "Invalid day in date of birth. Day is not valid for that month",
                    "DayOfMonth");
        }
        if (rawMessage.contains("Invalid value for Year")) {
            return "Invalid year in date of birth";
        }
        return "Invalid date format. Use YYYY-MM-DD (example: 2003-05-15)";
    }

    private static String extractDetail(String message, String friendly, String token) {
        int idx = message.indexOf(token);
        if (idx < 0) {
            return friendly;
        }
        int colon = message.lastIndexOf(':');
        if (colon >= 0 && colon < message.length() - 1) {
            return friendly + ": " + message.substring(colon + 1).trim();
        }
        return friendly;
    }
}
