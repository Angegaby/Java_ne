package NE.JAVA.util;

public final class SearchKeywordUtils {

    private SearchKeywordUtils() {
    }

    public static String normalize(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return null;
        }
        return keyword.trim();
    }
}
