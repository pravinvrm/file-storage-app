# File Storage Spring Boot Application (Complete)

This project provides file storage with pluggable backends (Local, AWS S3, Google Cloud Storage, Google Drive, Azure Blob Storage),
streaming downloads, presigned URL generation, and a Docker Compose setup for local testing (MySQL + app).

Author: Pravin Verma

## Features added in this "complete" package
- Streaming downloads (avoids buffering large files in memory for S3/GCS/Azure where possible).
- Pre-signed URL generation endpoints for S3, GCS, and Azure (`/api/files/{id}/presign?expirySeconds=3600`).
- Google Drive upload/download via service account support.
- Dockerfile + docker-compose.yml for local run with MySQL.

## Running with Docker Compose (local test)
1. Build & start:
   ```bash
   docker compose up --build
   ```
2. The app will be available at `http://localhost:8080` and Swagger UI at `/swagger-ui/index.html`.
3. To switch provider set `APP_STORAGE_PROVIDER` env or update `application.yml` accordingly. Use `local`, `s3`, `gcs`, `gdrive`, or `azure`.

## Credentials & setup
- **MySQL**: docker-compose sets root/password and database `filedb`.
- **AWS S3**: configure AWS credentials via environment or `~/.aws/credentials`, set `app.storage.s3.bucket` and `app.storage.s3.region`.
- **GCS**: set `GOOGLE_APPLICATION_CREDENTIALS` to a service account JSON with Storage permissions, and set `app.storage.gcs.bucket`.
- **Google Drive**: provide a service account JSON via `app.storage.gdrive.credentialsPath` or `GOOGLE_APPLICATION_CREDENTIALS`, and optionally `app.storage.gdrive.folderId`.
- **Azure**: set `app.storage.azure.connectionString` and `app.storage.azure.container`, or set `AZURE_BLOB_ENDPOINT` and use managed identity.

## Notes
- Presigned URL generation for Google Drive is not implemented (Drive uses permissions/sharing APIs instead).
- The code is provided as a starting point — for production harden credentials, add retries, multipart upload for large files, and streaming where appropriate.

