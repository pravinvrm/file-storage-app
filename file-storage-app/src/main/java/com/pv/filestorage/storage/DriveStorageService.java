package com.pv.filestorage.storage;

import com.google.api.client.http.InputStreamContent;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.json.jackson2.JacksonFactory;
import com.google.api.services.drive.Drive;
import com.google.api.services.drive.model.File;
import com.google.auth.http.HttpCredentialsAdapter;
import com.google.auth.oauth2.ServiceAccountCredentials;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.security.GeneralSecurityException;
import java.util.Collections;

/**
 * DriveStorageService - Google Drive integration using service account credentials.
 *
 * Requires a service account JSON file path set via environment variable GOOGLE_APPLICATION_CREDENTIALS
 * or by setting `app.storage.gdrive.credentialsPath` to a local file path.
 *
 * Note: Files uploaded to Drive will be created in the service-account's drive or under a shared folder if folderId is provided.
 *
 * Author: Pravin Verma
 */
@Service("gdriveStorageService")
@ConditionalOnProperty(name="app.storage.provider" , havingValue="gdrive")
public class DriveStorageService implements StorageService {

    private final Drive drive;
    private final String folderId;

    public DriveStorageService(@Value("${app.storage.gdrive.credentialsPath:}") String credentialsPath,
                               @Value("${app.storage.gdrive.folderId:}") String folderId) throws IOException {
        try {
            InputStream credStream = null;
            if (credentialsPath != null && !credentialsPath.isBlank()) {
                credStream = new FileInputStream(credentialsPath);
            } else if (System.getenv("GOOGLE_APPLICATION_CREDENTIALS") != null) {
                credStream = new FileInputStream(System.getenv("GOOGLE_APPLICATION_CREDENTIALS"));
            }
            if (credStream == null) throw new IllegalArgumentException("Provide GDrive service account credentials path via app.storage.gdrive.credentialsPath or GOOGLE_APPLICATION_CREDENTIALS");
            ServiceAccountCredentials creds = (ServiceAccountCredentials) ServiceAccountCredentials.fromStream(credStream)
                    .createScoped(Collections.singletonList("https://www.googleapis.com/auth/drive"));
            this.drive = new Drive.Builder(GoogleNetHttpTransport.newTrustedTransport(), JacksonFactory.getDefaultInstance(), new HttpCredentialsAdapter(creds))
                    .setApplicationName("file-storage-app")
                    .build();
            this.folderId = folderId;
        } catch (GeneralSecurityException e) {
            throw new IOException(e);
        }
    }

    @Override
    public String store(MultipartFile file) throws IOException {
        File fileMetadata = new File();
        fileMetadata.setName(file.getOriginalFilename());
        if (folderId != null && !folderId.isBlank()) {
            fileMetadata.setParents(Collections.singletonList(folderId));
        }
        InputStreamContent mediaContent = new InputStreamContent(file.getContentType(), file.getInputStream());
        File uploaded = drive.files().create(fileMetadata, mediaContent).setFields("id").execute();
        return uploaded.getId();
    }

    @Override
    public Resource loadAsResource(String key) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        drive.files().get(key).executeMediaAndDownloadTo(baos);
        byte[] data = baos.toByteArray();
        return new InputStreamResource(new ByteArrayInputStream(data));
    }

    @Override
    public void delete(String key) throws IOException {
        drive.files().delete(key).execute();
    }

    @Override
    public String generatePresignedUrl(String key, long expirySeconds) throws IOException {
        // Google Drive doesn't offer simple signed URLs via SDK; instead you can create a permission with 'anyone' and take webContentLink.
        throw new UnsupportedOperationException("Google Drive presigned URL generation not supported. Consider creating a shareable link via permissions API.");
    }
}
