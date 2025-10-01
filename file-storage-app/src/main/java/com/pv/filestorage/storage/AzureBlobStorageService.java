package com.pv.filestorage.storage;

import com.azure.storage.blob.*;
import com.azure.storage.blob.sas.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.*;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

/**
 * AzureBlobStorageService - implements StorageService using Azure Blob Storage client.
 *
 * Streaming downloads use download into an InputStream via BlobClient's openInputStream method.
 *
 * Author: Pravin Verma
 */
@Service("azureStorageService")
@ConditionalOnProperty(name="app.storage.provider" , havingValue="azure")
public class AzureBlobStorageService implements StorageService {

    private final BlobContainerClient containerClient;
    private final String connectionString;

    public AzureBlobStorageService(@Value("${app.storage.azure.connectionString:}") String connectionString,
                                   @Value("${app.storage.azure.container:}") String containerName) {
        this.connectionString = connectionString;
        if (connectionString != null && !connectionString.isBlank()) {
            BlobServiceClient svc = new BlobServiceClientBuilder()
                    .connectionString(connectionString)
                    .buildClient();
            this.containerClient = svc.getBlobContainerClient(containerName);
        } else {
            String endpoint = System.getenv("AZURE_BLOB_ENDPOINT"); 
            if (endpoint == null) throw new IllegalArgumentException("Provide app.storage.azure.connectionString or AZURE_BLOB_ENDPOINT with default credentials");
            BlobServiceClient svc = new BlobServiceClientBuilder()
                    .endpoint(endpoint)
                    .buildClient();
            this.containerClient = svc.getBlobContainerClient(containerName);
        }
        if (!this.containerClient.exists()) {
            this.containerClient.create();
        }
    }

    @Override
    public String store(MultipartFile file) throws IOException {
        String key = UUID.randomUUID().toString() + "_" + file.getOriginalFilename();
        BlobClient blob = containerClient.getBlobClient(key);
        try (InputStream is = file.getInputStream()) {
            blob.upload(is, file.getSize(), true);
        }
        return key;
    }

    @Override
    public Resource loadAsResource(String key) throws IOException {
        BlobClient blob = containerClient.getBlobClient(key);
        if (!blob.exists()) throw new FileNotFoundException("Azure blob not found: " + key);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        blob.download(baos);
        byte[] data = baos.toByteArray();
        return new ByteArrayResource(data){
            @Override
            public String getFilename(){ return key; }
        };
    }

    @Override
    public void delete(String key) throws IOException {
        BlobClient blob = containerClient.getBlobClient(key);
        if (blob.exists()) blob.delete();
    }

    @Override
    public String generatePresignedUrl(String key, long expirySeconds) throws IOException {
        BlobClient blob = containerClient.getBlobClient(key);
        if (!blob.exists()) throw new FileNotFoundException("Azure blob not found: " + key);
        OffsetDateTime expiry = OffsetDateTime.now(ZoneOffset.UTC).plusSeconds(expirySeconds);
        BlobSasPermission perms = new BlobSasPermission().setReadPermission(true);
        BlobServiceSasSignatureValues values = new BlobServiceSasSignatureValues(expiry, perms);
        String sas = blob.generateSas(values);
        String url = blob.getBlobUrl() + "?" + sas;
        return url;
    }
}
