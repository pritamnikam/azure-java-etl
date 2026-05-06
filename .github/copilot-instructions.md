# Enterprise Standards: Azure Java ETL
- Language: Java 17 (LTS), Maven 3.8+
- Infrastructure: Modular ARM Templates (JSON). No Bicep/Terraform.
- Auth: Strictly use User-Assigned Managed Identity via DefaultAzureCredential.
- Networking: All resources must use Private Endpoints. VNET Integration enabled.
- CI/CD: Pipeline must zip ARM templates and upload to Artifactory using 'jfrog' CLI.
- No Spring Cloud: Use 'com.microsoft.azure.functions:azure-functions-java-library'.

# Archival Logic Rules
- The Archival function must use a TimerTrigger (`0 0 2 * * *`).
- Use the `BlobServiceClient` to perform a "Start Copy" from 'ingress' to 'archive'.
- Only delete the source blob *after* the copy status is 'Success'.