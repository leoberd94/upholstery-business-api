package com.fechup.modelos;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;


@Data
@Entity
@Table(name = "gallery_images_Cleaning")
public class GalleryImageCleaning {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // URLs de las 3 versiones WebP
    @Column(name = "url_small", nullable = false, length = 500)
    private String urlSmall;

    @Column(name = "url_medium", nullable = false, length = 500)
    private String urlMedium;

    @Column(name = "url_large", nullable = false, length = 500)
    private String urlLarge;

    @Column(nullable = false, length = 500)
    @Deprecated
    private String url; // Compatibilidad

    // Metadata básica
    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 100)
    private String category;

    @Column(name = "file_name", length = 255)
    private String fileName;

    // Tamaños de archivo
    @Column(name = "file_size_original")
    private Long fileSizeOriginal;

    @Column(name = "file_size_small")
    private Long fileSizeSmall;

    @Column(name = "file_size_medium")
    private Long fileSizeMedium;

    @Column(name = "file_size_large")
    private Long fileSizeLarge;

    // Tipos
    @Column(name = "file_type_original", length = 50)
    private String fileTypeOriginal;

    @Column(name = "file_type", length = 50)
    private String fileType;

    // Dimensiones originales
    @Column(name = "original_width")
    private Integer originalWidth;

    @Column(name = "original_height")
    private Integer originalHeight;

    // Timestamps
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "is_active")
    private Boolean isActive = true;

    @Column(name = "display_order")
    private Integer displayOrder = 0;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (fileType == null) {
            fileType = "image/webp";
        }
        if (url == null && urlLarge != null) {
            url = urlLarge;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
