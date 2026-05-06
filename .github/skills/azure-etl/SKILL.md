# Skill: Azure-Private-ETL-Processor
Description: Logic for Summary-triggered CSV validation and internal REST POST.

## Architecture Blueprint
1. BlobTrigger on `ingress/{name}-summary.csv`.
2. Manual fetch of `ingress/{name}-transactions.csv` using Azure Storage SDK.
3. Row-by-row streaming validation (Jackson CSV).
4. REST call to internal app via java.net.http.HttpClient.
5. Secondary Timer-Trigger (0 0 2 * * *) to move 'ingress' blobs to 'archive'.

## ARM Requirements
- Storage: 2 containers (ingress, archive), TLS 1.2, HNS disabled.
- Function: Elastic Premium (EP1) for VNET support.
- Config: Use `AzureWebJobsStorage__accountName` (not connection strings).

## Archival Policy
- **Trigger**: TimerTrigger set to `0 0 2 * * *` (Daily at 2 AM).
- **Security**: Use `DefaultAzureCredential` for both source and destination clients.
- **Pattern**: "Copy-then-Delete" to ensure no data loss if the copy fails.
- **Scope**: Iterate through the entire `ingress` container.

## Validation Logic Rules
- **Summary Validation**: Must use `CsvMapper` to parse columns. Do not use simple string matching.
- **Fail-Fast**: If `validateSummary` returns false, the function must exit immediately without fetching the transaction blob.
- **Header Check**: Validation must specifically target the 'Status' header.