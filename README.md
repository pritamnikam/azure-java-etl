# Azure Java ETL Pipeline

## Overview
This project handles daily file ingestion. It triggers on a `summary.csv`, validates it, and then processes a corresponding `transactions.csv`.

## Setup Instructions
1. **Infra:** Deploy the ARM templates in `/infra/arm`.
2. **Identity:** Ensure the User-Assigned Managed Identity has the 'Storage Blob Data Contributor' role on the storage account.
3. **Environment Variables:**
   - `STORAGE_ACCOUNT_NAME`: Name of your Azure storage.
   - `INTERNAL_APP_URL`: The endpoint of your internal REST service.
4. **Build:** Run `mvn clean package`.
5. **Test:** Upload a file named `daily-summary.csv` and `daily-transactions.csv` to the `ingress` container.

## Key Design Choices
- **Vanilla Java:** No Spring overhead for fast cold starts.
- **Identity-Based:** No keys stored in settings.
- **Private Ready:** ARM templates include placeholders for VNET integration.

### Housekeeping (Archival)
- The `ArchiveCleanup` function runs daily at 2:00 AM.
- It moves all contents from the `ingress` container to the `archive` container.
- It uses the same Managed Identity permissions as the primary processor.


# Azure Java ETL: Transaction Processor

## 🚀 Getting Started

### 1. Infrastructure (ARM)
Deploy the templates located in `/infra/arm`. Ensure the `baseName` parameter follows company naming conventions.
```bash
az deployment group create --resource-group <rg-name> --template-file main.json
```

### 2. Security (Identity)
The code uses `DefaultAzureCredential`. Ensure the Function's **User-Assigned Managed Identity** has the `Storage Blob Data Contributor` role assigned on the storage account.

### 3. CI/CD Flow
1. **CI**: Build JAR via Maven -> Zip ARM templates -> Upload both to Artifactory.
2. **CD**: Pull from Artifactory -> Run ARM deployment -> Deploy Function ZIP.

### 4. Local Run
Set these environment variables in `local.settings.json`:
- `STORAGE_ACCOUNT_NAME`: yourstorageaccount
- `INTERNAL_APP_URL`: https://internal-api.company.com/v1/transactions
- `AzureWebJobsStorage`: Use identity or a local emulator string.


### 4. Maintenance & Support
Since you are using **GitHub Copilot**, you can now use your `copilot-instructions.md` to perform "Context-Aware" updates. For example:

*   **To add logging:** *"@workspace Add App Insights custom telemetry to track the size of CSVs processed in the run() method."*
*   **To add resilience:** *"@workspace Implement a retry policy with exponential backoff for the postToInternalApp() method."*
