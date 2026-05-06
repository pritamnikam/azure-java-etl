package com.company.etl;

import com.microsoft.azure.functions.annotation.*;
import com.microsoft.azure.functions.*;
import com.azure.storage.blob.*;
import com.azure.identity.DefaultAzureCredentialBuilder;
import java.net.http.*;
import java.net.*;

/**
 * Handles transaction processing logic.
 */
public class TransactionHandler {

    /**
     * Azure Function triggered by a new summary CSV file in Blob Storage.
     * Validates the summary, fetches the corresponding transaction CSV, and posts it to an internal app.
     * @param summary The content of the summary CSV file.
     * @param fileName The name of the summary file (extracted from the blob path).
     * @param context The execution context for logging.
     */
    @FunctionName("ProcessSummaryAndTransactions")
    public void run(
        @BlobTrigger(name = "summary", 
                     path = "ingress/{name}-summary.csv", 
                     connection = "AzureWebJobsStorage") String summary,
        @BindingName("name") String fileName,
        final ExecutionContext context
    ) {
        context.getLogger().info("Summary file detected: " + fileName);
        try {
            // 1. Validate Summary Logic
            if (!validateSummary(summary)) {
                context.getLogger().warning("Validation Failed for Summary: " + fileName);
                return;
            }

            // 2. Fetch Transaction CSV using Managed Identity
            String csvData = fetchCsvBlob(fileName);

            // 3. POST to Internal App
            postToInternalApp(csvData);
        } catch (Exception e) {
            context.getLogger().severe("Error processing transactions: " + e.getMessage());
        } 
    }

    /**
     * ArchiveCleanup: Runs every day at 2 AM to move processed files.
     * Moves blobs from 'ingress' to 'archive' container.
     */
    @FunctionName("ArchiveCleanup")
    public void archiveFiles(
        @TimerTrigger(name = "archiveTimer", schedule = "0 0 2 * * *") String timerInfo,
        final ExecutionContext context
    ) {
        context.getLogger().info("Starting daily archival process...");

        try {
            String accountName = System.getenv("STORAGE_ACCOUNT_NAME");
            BlobServiceClient blobServiceClient = new BlobServiceClientBuilder()
                .endpoint("https://" + accountName + ".blob.core.windows.net/")
                .credential(new DefaultAzureCredentialBuilder().build())
                .buildClient();

            BlobContainerClient ingressContainer = blobServiceClient.getBlobContainerClient("ingress");
            BlobContainerClient archiveContainer = blobServiceClient.getBlobContainerClient("archive");

            // List all blobs in ingress
            ingressContainer.listBlobs().forEach(blobItem -> {
                String blobName = blobItem.getName();
                context.getLogger().info("Archiving: " + blobName);

                BlobClient sourceClient = ingressContainer.getBlobClient(blobName);
                BlobClient destClient = archiveContainer.getBlobClient(blobName);

                // Start the copy operation from ingress to archive
                destClient.copyFromUrl(sourceClient.getBlobUrl());

                // Delete the original only after successful copy
                sourceClient.delete();
                context.getLogger().info("Successfully moved " + blobName + " to archive.");
            });

        } catch (Exception e) {
            context.getLogger().severe("Archival process failed: " + e.getMessage());
        }
    }

    /**
     * Validates the summary CSV data.
     * Checks for correct headers and ensures the 'Status' column is 'Success'.
     * 
     * @param summary The raw CSV content from the summary file.
     * @return true if the summary is valid and indicates success; false otherwise.
     */
    private boolean validateSummary(String summary) {
        if (summary == null || summary.isBlank()) {
            return false;
        }

        try {
            com.fasterxml.jackson.dataformat.csv.CsvMapper mapper = 
                new com.fasterxml.jackson.dataformat.csv.CsvMapper();
            
            // Use a schema that treats the first line as a header
            com.fasterxml.jackson.dataformat.csv.CsvSchema schema = 
                com.fasterxml.jackson.dataformat.csv.CsvSchema.emptySchema().withHeader();

            com.fasterxml.jackson.databind.MappingIterator<java.util.Map<String, String>> it = 
                mapper.readerFor(java.util.Map.class)
                    .with(schema)
                    .readValues(summary);

            if (!it.hasNext()) {
                return false; // Empty file
            }

            // Check the first row for the specific 'Status' column
            java.util.Map<String, String> firstRow = it.next();
            String status = firstRow.get("Status");

            // Return true only if 'Status' column exists and equals 'Success' (case-insensitive)
            return "Success".equalsIgnoreCase(status);

        } catch (Exception e) {
            // Log the error via the ExecutionContext if available, or return false
            return false; 
        }
    }

    /**
     * Fetches CSV data from Azure Blob Storage.
     * @param name The name of the file to fetch.
     * @return The CSV data as a string.
     */
    private String fetchCsvBlob(String name) {
        // Dynamically build the endpoint from environment variables
        String accountName = System.getenv("STORAGE_ACCOUNT_NAME");
        String endpoint = String.format("https://%s.blob.core.windows.net/", accountName);

        BlobServiceClient blobServiceClient = new BlobServiceClientBuilder()
            .endpoint(endpoint)
            .credential(new DefaultAzureCredentialBuilder().build())
            .buildClient();
            
        BlobClient blobClient = blobServiceClient.getBlobContainerClient("ingress")
                                                 .getBlobClient(name + "-transactions.csv");
        
        return blobClient.downloadContent().toString();
    }

    /**
     * Posts data to the internal application with exponential backoff retry policy.
     * @param csvData The CSV data to post.
     * @throws Exception If an error occurs during the POST request after all retries are exhausted.
     */
    private void postToInternalApp(String csvData) throws Exception {
        int maxRetries = 3;
        long initialDelayMs = 1000;
        double backoffMultiplier = 2.0;
        long maxDelayMs = 8000;
        
        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            try {
                HttpClient client = HttpClient.newHttpClient();
                HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(System.getenv("INTERNAL_APP_URL")))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(csvData)) // In production, convert CSV to JSON here
                    .timeout(java.time.Duration.ofSeconds(10))
                    .build();

                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
                
                // Treat 2xx status codes as success
                if (response.statusCode() >= 200 && response.statusCode() < 300) {
                    return; // Success
                }
                
                // Treat 5xx and certain 4xx (429) as transient errors
                if (response.statusCode() >= 500 || response.statusCode() == 429) {
                    if (attempt < maxRetries) {
                        long delayMs = Math.min((long) (initialDelayMs * Math.pow(backoffMultiplier, attempt)), maxDelayMs);
                        Thread.sleep(delayMs);
                        continue;
                    }
                }
                
                // For other status codes, throw immediately
                throw new RuntimeException("HTTP " + response.statusCode() + ": " + response.body());
                
            } catch (java.net.ConnectException | java.net.SocketException | java.io.IOException e) {
                // Transient network errors - retry with backoff
                if (attempt < maxRetries) {
                    long delayMs = Math.min((long) (initialDelayMs * Math.pow(backoffMultiplier, attempt)), maxDelayMs);
                    Thread.sleep(delayMs);
                } else {
                    throw e;
                }
            } catch (java.net.http.HttpTimeoutException e) {
                // Timeout errors - retry with backoff
                if (attempt < maxRetries) {
                    long delayMs = Math.min((long) (initialDelayMs * Math.pow(backoffMultiplier, attempt)), maxDelayMs);
                    Thread.sleep(delayMs);
                } else {
                    throw e;
                }
            }
        }
    }
}