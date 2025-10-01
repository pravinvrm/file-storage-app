package com.pv.filestorage.storage;

import com.google.cloud.ReadChannel;
import com.google.cloud.storage.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.*;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.channels.Channels;
import java.util.UUID;

/**
 * GcsStorageService - implements StorageService using Google Cloud Storage client.
 *
 * Streaming downloads use ReadChannel to stream without buffering full object in memory.
 *
 * Author: Pravin Verma
 */
@Service("gcsStorageService")
@ConditionalOnProperty(name="app.storage.provider" , havingValue="gcs")
public class GcsStorageService implements StorageService {

    private final Storage storage;
    private final String bucket;

    public GcsStorageService(@Value("${app.storage.gcs.bucket:}") String bucket) {
        this.storage = StorageOptions.getDefaultInstance().getService();
        this.bucket = bucket;
    }

    @Override
    public String store(MultipartFile file) throws IOException {
        if (bucket == null || bucket.isBlank()) throw new IOException("GCS bucket not configured (app.storage.gcs.bucket)");
        String key = UUID.randomUUID().toString() + "_" + file.getOriginalFilename();
        BlobId blobId = BlobId.of(bucket, key);
        BlobInfo blobInfo = BlobInfo.newBuilder(blobId).setContentType(file.getContentType()).build();
        try (InputStream is = file.getInputStream()) {
            storage.create(blobInfo, is);
        }
        return key;
    }

    @Override
    public Resource loadAsResource(String key) throws IOException {
        if (bucket == null || bucket.isBlank()) throw new IOException("GCS bucket not configured (app.storage.gcs.bucket)");
        Blob blob = storage.get(BlobId.of(bucket, key));
        if (blob == null) throw new FileNotFoundException("GCS object not found: " + key);
        ReadChannel reader = blob.reader();
        InputStream is = Channels.newInputStream(reader);
        return new InputStreamResource(is){
            @Override
            public String getFilename(){ return key; }
        };
    }

    @Override
    public void delete(String key) throws IOException {
        if (bucket == null || bucket.isBlank()) throw new IOException("GCS bucket not configured (app.storage.gcs.bucket)");
        storage.delete(BlobId.of(bucket, key));
    }

    @Override
    public String generatePresignedUrl(String key, long expirySeconds) throws IOException {
        if (bucket == null || bucket.isBlank()) throw new IOException("GCS bucket not configured (app.storage.gcs.bucket)");
        BlobInfo blobInfo = BlobInfo.newBuilder(BlobId.of(bucket, key)).build();
        java.net.URL url = storage.signUrl(blobInfo, expirySeconds, java.util.concurrent.TimeUnit.SECONDS);
        return url.toString();
    }
}
