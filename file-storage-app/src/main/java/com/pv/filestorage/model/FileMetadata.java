package com.pv.filestorage.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "files")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FileMetadata {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String originalFileName;
    private String storageKey; // path or provider-specific id
    private String contentType;
    private Long size;
    private String provider; // local, s3, gcs, gdrive, azure
    private Instant uploadedAt;
}
