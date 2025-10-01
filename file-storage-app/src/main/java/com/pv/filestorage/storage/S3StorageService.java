package com.pv.filestorage.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.*;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.*;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import java.io.*;
import java.time.Duration;
import java.util.UUID;

/**
 * S3StorageService - implements StorageService using AWS S3 (AWS SDK v2)
 *
 * Streaming downloads return an InputStream-backed Resource to avoid buffering large objects in memory.
 *
 * Author: Pravin Verma
 */
@Service("s3StorageService")
@ConditionalOnProperty(name="app.storage.provider" , havingValue="s3")
public class S3StorageService implements StorageService {

    private final S3Client s3;
    private final S3Presigner presigner;
    private final String bucket;

    public S3StorageService(@Value("${app.storage.s3.region:us-east-1}") String region,
                            @Value("${app.storage.s3.bucket:}") String bucket) {
        this.bucket = bucket;
        Region r = Region.of(region);
        this.s3 = S3Client.builder()
                .region(r)
                .credentialsProvider(DefaultCredentialsProvider.create())
                .build();
        this.presigner = S3Presigner.builder().region(r).credentialsProvider(DefaultCredentialsProvider.create()).build();
    }

    @Override
    public String store(MultipartFile file) throws IOException {
        if (bucket == null || bucket.isBlank()) throw new IOException("S3 bucket not configured (app.storage.s3.bucket)"); 
        String key = UUID.randomUUID().toString() + "_" + file.getOriginalFilename();
        PutObjectRequest por = PutObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .contentType(file.getContentType())
                .contentLength(file.getSize())
                .build();
        try (InputStream is = file.getInputStream()) {
            s3.putObject(por, RequestBody.fromInputStream(is, file.getSize()));
        }
        return key;
    }

    @Override
    public Resource loadAsResource(String key) throws IOException {
        if (bucket == null || bucket.isBlank()) throw new IOException("S3 bucket not configured (app.storage.s3.bucket)");
        try {
            GetObjectRequest gor = GetObjectRequest.builder().bucket(bucket).key(key).build();
            ResponseInputStream<GetObjectResponse> resp = s3.getObject(gor);
            return new InputStreamResource(resp){
                @Override
                public String getFilename(){ return key; }
            };
        } catch (NoSuchKeyException e) {
            throw new FileNotFoundException("S3 object not found: " + key);
        }
    }

    @Override
    public void delete(String key) throws IOException {
        if (bucket == null || bucket.isBlank()) throw new IOException("S3 bucket not configured (app.storage.s3.bucket)");
        DeleteObjectRequest dor = DeleteObjectRequest.builder().bucket(bucket).key(key).build();
        s3.deleteObject(dor);
    }

    @Override
    public String generatePresignedUrl(String key, long expirySeconds) throws IOException {
        if (bucket == null || bucket.isBlank()) throw new IOException("S3 bucket not configured (app.storage.s3.bucket)");
        GetObjectRequest getReq = GetObjectRequest.builder().bucket(bucket).key(key).build();
        GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                .getObjectRequest(getReq)
                .signatureDuration(Duration.ofSeconds(expirySeconds))
                .build();
        return presigner.presignGetObject(presignRequest).url().toString();
    }
}
