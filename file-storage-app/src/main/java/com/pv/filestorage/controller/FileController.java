package com.pv.filestorage.controller;

import com.pv.filestorage.model.FileMetadata;
import com.pv.filestorage.repo.FileMetadataRepository;
import com.pv.filestorage.storage.StorageService;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Instant;

/**
 * FileController - REST endpoints for upload/download of files.
 *
 * Author: Pravin Verma
 */
@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
@Tag(name = "Files", description = "Upload / download files")
public class FileController {

    private final StorageService storageService;
    private final FileMetadataRepository repo;

    @Value("${app.storage.provider:local}")
    private String provider;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<FileMetadata> upload(@RequestParam("file") MultipartFile file) throws IOException {
        String key = storageService.store(file);
        FileMetadata meta = FileMetadata.builder()
                .originalFileName(file.getOriginalFilename())
                .contentType(file.getContentType())
                .size(file.getSize())
                .storageKey(key)
                .provider(provider)
                .uploadedAt(Instant.now())
                .build();
        FileMetadata saved = repo.save(meta);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable Long id) throws IOException {
        FileMetadata meta = repo.findById(id).orElseThrow(() -> new RuntimeException("File metadata not found"));
        Resource resource = storageService.loadAsResource(meta.getStorageKey());
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(meta.getContentType() == null ? "application/octet-stream" : meta.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + meta.getOriginalFileName() + "")
                .body(resource);
    }

    @GetMapping("/{id}/stream")
    public ResponseEntity<Resource> stream(@PathVariable Long id) throws IOException {
        FileMetadata meta = repo.findById(id).orElseThrow(() -> new RuntimeException("File metadata not found"));
        Resource resource = storageService.loadAsResource(meta.getStorageKey());
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(meta.getContentType() == null ? "application/octet-stream" : meta.getContentType()))
                .body(resource);
    }

    @GetMapping("/{id}/presign")
    public ResponseEntity<String> presign(@PathVariable Long id, @RequestParam(defaultValue = "3600") long expirySeconds) throws IOException {
        FileMetadata meta = repo.findById(id).orElseThrow(() -> new RuntimeException("File metadata not found"));
        String url = storageService.generatePresignedUrl(meta.getStorageKey(), expirySeconds);
        return ResponseEntity.ok(url);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) throws IOException {
        FileMetadata meta = repo.findById(id).orElseThrow(() -> new RuntimeException("File metadata not found"));
        storageService.delete(meta.getStorageKey());
        repo.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}")
    public ResponseEntity<FileMetadata> getMeta(@PathVariable Long id) {
        FileMetadata meta = repo.findById(id).orElseThrow(() -> new RuntimeException("File metadata not found"));
        return ResponseEntity.ok(meta);
    }
}
