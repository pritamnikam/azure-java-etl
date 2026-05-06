package com.company.etl.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;

@DisplayName("Validator Tests")
public class ValidatorTest {

    private static final String VALID_CSV_10_RECORDS = """
            TransactionID,AccountID,Amount,Currency,Merchant,Category,Timestamp
            TXN001,ACC-5521,450.00,INR,Amazon India,Shopping,2026-05-04T08:00:00Z
            TXN002,ACC-1029,1200.50,INR,BigBasket,Groceries,2026-05-04T08:15:00Z
            TXN003,ACC-8842,75.00,INR,Zomato,Food,2026-05-04T08:45:00Z
            TXN004,ACC-3310,2500.00,INR,Airtel,Utilities,2026-05-04T09:00:00Z
            TXN005,ACC-5521,15.00,INR,Apple Services,Subscription,2026-05-04T09:10:00Z
            TXN006,ACC-9901,45.25,INR,Starbucks,Coffee,2026-05-04T09:25:00Z
            TXN007,ACC-2214,890.00,INR,Uber India,Travel,2026-05-04T09:30:00Z
            TXN008,ACC-7756,120.00,INR,Netflix,Entertainment,2026-05-04T09:45:00Z
            TXN009,ACC-4432,600.00,INR,Cult.fit,Health,2026-05-04T10:00:00Z
            TXN010,ACC-5521,320.00,INR,BookMyShow,Entertainment,2026-05-04T10:15:00Z
            """;

    @Test
    @DisplayName("Should return true for valid 10-record CSV")
    void testValidTransactionData() throws IOException {
        assertTrue(Validator.isValidTransactionData(VALID_CSV_10_RECORDS),
                "Valid CSV with 10 transaction records should pass validation");
    }

    @Test
    @DisplayName("Should return false when a field is blank")
    void testInvalidTransactionDataWithBlankField() throws IOException {
        String invalidCsv = """
                TransactionID,AccountID,Amount,Currency,Merchant,Category,Timestamp
                TXN001,ACC-5521,450.00,INR,Amazon India,Shopping,2026-05-04T08:00:00Z
                TXN002,ACC-1029,,INR,BigBasket,Groceries,2026-05-04T08:15:00Z
                """;
        assertFalse(Validator.isValidTransactionData(invalidCsv),
                "CSV with blank Amount field should fail validation");
    }

    @Test
    @DisplayName("Should return false when a field has only whitespace")
    void testInvalidTransactionDataWithWhitespaceField() throws IOException {
        String invalidCsv = """
                TransactionID,AccountID,Amount,Currency,Merchant,Category,Timestamp
                TXN001,ACC-5521,450.00,INR,   ,Shopping,2026-05-04T08:00:00Z
                """;
        assertFalse(Validator.isValidTransactionData(invalidCsv),
                "CSV with whitespace-only Merchant field should fail validation");
    }

    @Test
    @DisplayName("Should return true for single valid transaction")
    void testValidSingleTransaction() throws IOException {
        String singleTransactionCsv = """
                TransactionID,AccountID,Amount,Currency,Merchant,Category,Timestamp
                TXN001,ACC-5521,450.00,INR,Amazon India,Shopping,2026-05-04T08:00:00Z
                """;
        assertTrue(Validator.isValidTransactionData(singleTransactionCsv),
                "Single valid transaction record should pass validation");
    }

    @Test
    @DisplayName("Should return true for CSV with only header")
    void testValidCsvWithOnlyHeader() throws IOException {
        String headerOnlyCsv = "TransactionID,AccountID,Amount,Currency,Merchant,Category,Timestamp\n";
        assertTrue(Validator.isValidTransactionData(headerOnlyCsv),
                "CSV with only header and no data rows should pass validation");
    }

    @Test
    @DisplayName("Should return false when multiple fields are blank")
    void testInvalidTransactionDataWithMultipleBlankFields() throws IOException {
        String invalidCsv = """
                TransactionID,AccountID,Amount,Currency,Merchant,Category,Timestamp
                TXN001,,450.00,,Amazon India,Shopping,2026-05-04T08:00:00Z
                """;
        assertFalse(Validator.isValidTransactionData(invalidCsv),
                "CSV with multiple blank fields should fail validation");
    }

    @Test
    @DisplayName("Should handle IOExceptions gracefully")
    void testInvalidCsvFormat() {
        String malformedCsv = null;
        assertThrows(IOException.class, () -> Validator.isValidTransactionData(malformedCsv),
                "Null CSV content should throw IOException");
    }
}
