package com.pv.filestorage.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.*;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.PostConstruct;
import java.io.*;
import java.nio.file.*;

@Service("localStorageService")
@ConditionalOnProperty(name="app.storage.provider" , havingValue="local")
public class LocalStorageService implements StorageService {

    @Value("${app.storage.local.location:./data/uploads}")
    private String storageLocation;

    private Path rootLocation;

    @PostConstruct
    public void init() throws IOException {
        this.rootLocation = Paths.get(storageLocation).toAbsolutePath().normalize();
        Files.createDirectories(rootLocation);
    }

    @Override
    public String store(MultipartFile file) throws IOException {
        String filename = StringUtils.cleanPath(file.getOriginalFilename());
        if (filename.contains("..")) {
            throw new IOException("Invalid filename: " + filename);
        }
        String storedName = System.currentTimeMillis() + "_" + filename;
        Path target = rootLocation.resolve(storedName);
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        }
        return storedName;
    }

    @Override
    public Resource loadAsResource(String key) throws IOException {
        Path file = rootLocation.resolve(key);
        if (!Files.exists(file)) throw new FileNotFoundException("File not found: " + key);
        return new UrlResource(file.toUri());
    }

    @Override
    public void delete(String key) throws IOException {
        Path file = rootLocation.resolve(key);
        Files.deleteIfExists(file);
    }
}
