package com.fechup.modelos;


import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;


@Entity
@Data
@Table(name = "gallery_images_car")
public class GalleryImageCar {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ========================================
    // URLs de las 3 versiones WebP
    // ========================================

    @Column(name = "url_small", nullable = false, length = 500)
    private String urlSmall;  // 480px - móvil

    @Column(name = "url_medium", nullable = false, length = 500)
    private String urlMedium; // 768px - tablet

    @Column(name = "url_large", nullable = false, length = 500)
    private String urlLarge;  // 1200px - desktop

    // URL legacy (para compatibilidad con código viejo)
    @Column(nullable = false, length = 500)
    @Deprecated
    private String url; // Apunta a urlLarge por defecto

    // ========================================
    // Metadata básica
    // ========================================

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 100)
    private String category;

    @Column(name = "file_name", length = 255)
    private String fileName; // Nombre original del archivo subido

    // ========================================
    // Información de tamaños (en bytes)
    // ========================================

    @Column(name = "file_size_original")
    private Long fileSizeOriginal; // Tamaño del archivo original

    @Column(name = "file_size_small")
    private Long fileSizeSmall;

    @Column(name = "file_size_medium")
    private Long fileSizeMedium;

    @Column(name = "file_size_large")
    private Long fileSizeLarge;

    // ========================================
    // Tipo y formato
    // ========================================

    @Column(name = "file_type_original", length = 50)
    private String fileTypeOriginal; // e.g., "image/jpeg"

    @Column(name = "file_type", length = 50)
    private String fileType; // Siempre "image/webp"

    // ========================================
    // Dimensiones de la imagen original
    // ========================================

    @Column(name = "original_width")
    private Integer originalWidth;

    @Column(name = "original_height")
    private Integer originalHeight;

    // ========================================
    // Timestamps y control
    // ========================================

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "is_active")
    private Boolean isActive = true;

    @Column(name = "display_order")
    private Integer displayOrder = 0;

    // ========================================
    // Lifecycle Hooks
    // ========================================

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (fileType == null) {
            fileType = "image/webp";
        }
        // Mantener compatibilidad: url apunta a large por defecto
        if (url == null && urlLarge != null) {
            url = urlLarge;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

}
