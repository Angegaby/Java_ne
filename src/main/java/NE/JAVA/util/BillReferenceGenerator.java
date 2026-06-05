package NE.JAVA.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicLong;

public final class BillReferenceGenerator {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final AtomicLong COUNTER = new AtomicLong(0);

    private BillReferenceGenerator() {
    }

    public static String generate() {
        return "BILL-" + LocalDateTime.now().format(FORMATTER) + "-" + COUNTER.incrementAndGet();
    }
}
