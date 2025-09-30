package com.pv.filestorage.storage;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * StorageService - common operations for pluggable storage providers.
 *
 * Author: Pravin Verma
 */
public interface StorageService {
    /**
     * Store file and return a provider-specific key / id / path.
     */
    String store(MultipartFile file) throws IOException;

    /**
     * Load object as a Spring Resource for streaming.
     */
    Resource loadAsResource(String key) throws IOException;

    /**
     * Delete object identified by key.
     */
    void delete(String key) throws IOException;

    /**
     * Generate a presigned URL for direct access to a private object.
     * Default implementation throws UnsupportedOperationException; providers may override.
     *
     * @param key object key
     * @param expirySeconds expiry in seconds
     * @return URL string
     */
    default String generatePresignedUrl(String key, long expirySeconds) throws IOException {
        throw new UnsupportedOperationException("Pre-signed URLs not supported by this provider");
    }
}
