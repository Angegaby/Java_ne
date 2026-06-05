package NE.JAVA.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FieldValidationMessagesTest {

    @Test
    void nationalId_rejectsLetters() {
        assertEquals("National ID must not contain letters",
                FieldValidationMessages.nationalId("11998800123456AB"));
    }

    @Test
    void nationalId_rejectsWrongLength() {
        assertEquals("National ID must be exactly 16 digits",
                FieldValidationMessages.nationalId("12345"));
    }

    @Test
    void dateParse_invalidMonth() {
        String msg = FieldValidationMessages.dateOfBirthParseError(
                "Invalid value for MonthOfYear (valid values 1 - 12): 19");
        assertTrue(msg.contains("Month must be between 1 and 12"));
        assertTrue(msg.contains("19"));
    }
}
