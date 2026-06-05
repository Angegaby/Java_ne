package NE.JAVA.util;

public final class MonthYearFormatter {

    private static final String[] MONTHS = {
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
    };

    private MonthYearFormatter() {
    }

    public static String format(int month, int year) {
        if (month < 1 || month > 12) {
            return month + "/" + year;
        }
        return MONTHS[month - 1] + "/" + year;
    }

    public static String notificationMessage(String customerName, int month, int year, String amount) {
        return "Dear " + customerName + ",\nYour " + format(month, year)
                + " utility bill of " + amount + " FRW has been successfully processed.";
    }

    public static String paymentConfirmationMessage(String customerName, int month, int year, String balance) {
        return "Dear " + customerName + ",\nYour " + format(month, year)
                + " payment has been received. Balance: " + balance + " FRW.";
    }
}
