package com.pv.filestorage.config;

import com.pv.filestorage.storage.*;
import org.springframework.beans.factory.annotation.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * StorageConfiguration selects and exposes a StorageService implementation based on
 * the configuration property `app.storage.provider`.
 *
 * Author: Pravin Verma
 */
@Configuration
public class StorageConfiguration {

    @Value("${app.storage.provider:local}")
    private String provider;

    private final LocalStorageService local;
    private final S3StorageService s3;
    private final GcsStorageService gcs;
    private final DriveStorageService drive;
    private final AzureBlobStorageService azure;

    public StorageConfiguration(LocalStorageService local,
                                S3StorageService s3,
                                GcsStorageService gcs,
                                DriveStorageService drive,
                                AzureBlobStorageService azure) {
        this.local = local;
        this.s3 = s3;
        this.gcs = gcs;
        this.drive = drive;
        this.azure = azure;
    }

    @Bean
    public StorageService storageService() {
        switch (provider.toLowerCase()) {
            case "s3": return s3;
            case "gcs": return gcs;
            case "gdrive": return drive;
            case "azure": return azure;
            case "local":
            default: return local;
        }
    }
}
