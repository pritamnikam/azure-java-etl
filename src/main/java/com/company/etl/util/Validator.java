package main.java.com.company.etl.util;

import com.fasterxml.jackson.databind.MappingIterator;
import com.fasterxml.jackson.dataformat.csv.CsvMapper;
import com.fasterxml.jackson.dataformat.csv.CsvSchema;
import java.util.Map;
import java.io.IOException;

/**
 * A utility class for validating transaction data.
 */
public class Validator {
    
    public static boolean isValidTransactionData(String csvContent) throws IOException {
        CsvMapper mapper = new CsvMapper();
        // Assume first row is header
        CsvSchema schema = CsvSchema.emptySchema().withHeader();
        
        try (MappingIterator<Map<String, String>> it = mapper
                .readerFor(Map.class)
                .with(schema)
                .readValues(csvContent)) {
            
            while (it.hasNext()) {
                Map<String, String> row = it.next();
                // Logic: Check for nulls or empty columns
                if (row.values().stream().anyMatch(val -> val == null || val.isBlank())) {
                    return false; 
                }
                // Add specific business logic (e.g., TransactionID format) here
            }
        }
        return true;
    }
}