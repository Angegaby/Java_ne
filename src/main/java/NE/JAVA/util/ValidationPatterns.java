package NE.JAVA.util;

public final class ValidationPatterns {

    public static final String RWANDA_PHONE = "^(07[2389])[0-9]{7}$";
    public static final String METER_NUMBER = "^(WM|EM)-[0-9]{4,10}$";
    public static final String NATIONAL_ID = "^[0-9]{16}$";
    public static final String OTP_CODE = "^[0-9]{6}$";
    public static final String PASSWORD = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@#$!%*?&]).{8,100}$";

    private ValidationPatterns() {
    }
}
