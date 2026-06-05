package NE.JAVA.util;

import java.security.SecureRandom;

public final class OtpGenerator {

    private static final SecureRandom RANDOM = new SecureRandom();

    private OtpGenerator() {
    }

    public static String generate(int digits) {
        int bound = (int) Math.pow(10, digits);
        int otp = RANDOM.nextInt(bound);
        return String.format("%0" + digits + "d", otp);
    }
}
