package com.fechup.service;

import com.fechup.modelos.GalleryImageCleaning;
import com.fechup.interfaces.GalleryRepositoryCleaning;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class GalleryServiceCleaning {

    @Autowired
    private GalleryRepositoryCleaning galleryRepositoryCleaning;

    @Autowired
    private AmazonS3Service s3Service;

    @Autowired
    private ImageProcessingService imageProcessingService;

    @Value("${aws.s3.bucket-name}")
    private String s3BucketName;

    @Value("${aws.s3.region}")
    private String s3Region;

    private final String S3_BASE_URL_FORMAT = "https://%s.s3.%s.amazonaws.com/";

    // ========================================
    // HELPER METHODS
    // ========================================

    private String buildFullUrl(String s3Key) {
        if (s3Key == null || s3Key.isEmpty()) {
            return null;
        }
        String s3BaseUrl = String.format(S3_BASE_URL_FORMAT, s3BucketName, s3Region);
        return s3BaseUrl + s3Key;
    }

    private GalleryImageCleaning withFullUrls(GalleryImageCleaning image) {
        GalleryImageCleaning copy = new GalleryImageCleaning();
        copy.setId(image.getId());

        // URLs completas
        copy.setUrlSmall(buildFullUrl(image.getUrlSmall()));
        copy.setUrlMedium(buildFullUrl(image.getUrlMedium()));
        copy.setUrlLarge(buildFullUrl(image.getUrlLarge()));
        copy.setUrl(buildFullUrl(image.getUrl()));

        // Metadata
        copy.setTitle(image.getTitle());
        copy.setCategory(image.getCategory());
        copy.setFileName(image.getFileName());

        // Tamaños
        copy.setFileSizeOriginal(image.getFileSizeOriginal());
        copy.setFileSizeSmall(image.getFileSizeSmall());
        copy.setFileSizeMedium(image.getFileSizeMedium());
        copy.setFileSizeLarge(image.getFileSizeLarge());

        // Tipos
        copy.setFileType(image.getFileType());
        copy.setFileTypeOriginal(image.getFileTypeOriginal());

        // Dimensiones
        copy.setOriginalWidth(image.getOriginalWidth());
        copy.setOriginalHeight(image.getOriginalHeight());

        // Control
        copy.setIsActive(image.getIsActive());
        copy.setDisplayOrder(image.getDisplayOrder());
        copy.setCreatedAt(image.getCreatedAt());
        copy.setUpdatedAt(image.getUpdatedAt());

        return copy;
    }

    // ========================================
    // CREATE
    // ========================================

    public GalleryImageCleaning uploadImage(MultipartFile file, String title, String category) throws IOException {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("File is empty");
        }

        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new IllegalArgumentException("File must be an image");
        }

        long maxSize = 10 * 1024 * 1024; // 10MB
        if (file.getSize() > maxSize) {
            throw new IllegalArgumentException("File too large (max 10MB)");
        }

        System.out.println("\n🚀 Iniciando subida de imagen CLEANING");
        System.out.println("📸 Archivo: " + file.getOriginalFilename());
        System.out.println("📦 Tipo: " + contentType);
        System.out.println("💾 Tamaño: " + (file.getSize() / 1024) + " KB");

        // ✅ PROCESAR: Usa ImageProcessingService
        Map<String, Object> processedData = imageProcessingService.processAndUploadImageWithMetadata(
                file,
                "gallery/cleaning");

        // Extraer datos
        @SuppressWarnings("unchecked")
        Map<String, String> urls = (Map<String, String>) processedData.get("urls");

        @SuppressWarnings("unchecked")
        Map<String, Long> sizes = (Map<String, Long>) processedData.get("sizes");

        @SuppressWarnings("unchecked")
        Map<String, Integer> dimensions = (Map<String, Integer>) processedData.get("dimensions");

        // Crear entidad
        GalleryImageCleaning image = new GalleryImageCleaning();

        // URLs (claves S3, no URLs completas)
        image.setUrlSmall(urls.get("small"));
        image.setUrlMedium(urls.get("medium"));
        image.setUrlLarge(urls.get("large"));
        image.setUrl(urls.get("medium")); // Legacy: apunta a medium

        // Metadata
        image.setTitle(title);
        image.setCategory(category);
        image.setFileName(file.getOriginalFilename());

        // Tamaños
        image.setFileSizeOriginal(file.getSize());
        image.setFileSizeSmall(sizes.get("small"));
        image.setFileSizeMedium(sizes.get("medium"));
        image.setFileSizeLarge(sizes.get("large"));

        // Tipos
        image.setFileTypeOriginal(contentType);
        String outputFormat = (String) processedData.getOrDefault("outputFormat", "jpeg");
        image.setFileType("webp".equals(outputFormat) ? "image/webp" : "image/jpeg");

        // Dimensiones originales
        image.setOriginalWidth(dimensions.get("width"));
        image.setOriginalHeight(dimensions.get("height"));

        // Control
        image.setIsActive(true);

        // Display order
        List<GalleryImageCleaning> allImages = galleryRepositoryCleaning.findAll();
        int maxOrder = allImages.stream()
                .mapToInt(img -> img.getDisplayOrder() != null ? img.getDisplayOrder() : 0)
                .max()
                .orElse(0);
        image.setDisplayOrder(maxOrder + 1);

        // Timestamps
        image.setCreatedAt(LocalDateTime.now());
        image.setUpdatedAt(LocalDateTime.now());

        // Guardar
        GalleryImageCleaning saved = galleryRepositoryCleaning.save(image);

        System.out.println("✅ Imagen guardada en BD con ID: " + saved.getId());
        System.out.println("==========================================\n");

        return withFullUrls(saved);
    }

    public List<GalleryImageCleaning> uploadMultipleImages(
            MultipartFile[] files,
            String[] titles,
            String[] categories) throws IOException {
        List<GalleryImageCleaning> uploadedImages = new ArrayList<>();
        for (int i = 0; i < files.length; i++) {
            GalleryImageCleaning image = uploadImage(files[i], titles[i], categories[i]);
            uploadedImages.add(image);
        }
        return uploadedImages;
    }

    // ========================================
    // READ
    // ========================================

    public List<GalleryImageCleaning> getAllImages() {
        List<GalleryImageCleaning> allImages = galleryRepositoryCleaning.findAll();
        return allImages.stream()
                .map(this::withFullUrls)
                .collect(Collectors.toList());
    }

    public List<GalleryImageCleaning> getActiveImages() {
        List<GalleryImageCleaning> activeImages = galleryRepositoryCleaning.findByIsActiveTrueOrderByDisplayOrderAsc();
        return activeImages.stream()
                .map(this::withFullUrls)
                .collect(Collectors.toList());
    }

    public List<GalleryImageCleaning> getImagesByCategory(String category) {
        List<GalleryImageCleaning> categoryImages = galleryRepositoryCleaning
                .findByCategoryAndIsActiveTrueOrderByDisplayOrderAsc(category);
        return categoryImages.stream()
                .map(this::withFullUrls)
                .collect(Collectors.toList());
    }

    public GalleryImageCleaning getImageById(Long id) {
        GalleryImageCleaning image = galleryRepositoryCleaning.findById(id)
                .orElseThrow(() -> new RuntimeException("Image not found with id: " + id));
        return withFullUrls(image);
    }

    public List<String> getCategories() {
        return galleryRepositoryCleaning.findAll().stream()
                .map(GalleryImageCleaning::getCategory)
                .distinct()
                .sorted()
                .collect(Collectors.toList());
    }

    // ========================================
    // UPDATE
    // ========================================

    public GalleryImageCleaning updateImage(Long id, String title, String category, Integer displayOrder) {
        GalleryImageCleaning image = galleryRepositoryCleaning.findById(id)
                .orElseThrow(() -> new RuntimeException("Image not found with id: " + id));

        if (title != null && !title.trim().isEmpty()) {
            image.setTitle(title);
        }
        if (category != null && !category.trim().isEmpty()) {
            image.setCategory(category);
        }
        if (displayOrder != null) {
            image.setDisplayOrder(displayOrder);
        }

        image.setUpdatedAt(LocalDateTime.now());

        GalleryImageCleaning saved = galleryRepositoryCleaning.save(image);
        return withFullUrls(saved);
    }

    public GalleryImageCleaning toggleActive(Long id) {
        GalleryImageCleaning image = galleryRepositoryCleaning.findById(id)
                .orElseThrow(() -> new RuntimeException("Image not found with id: " + id));

        image.setIsActive(!image.getIsActive());
        image.setUpdatedAt(LocalDateTime.now());

        GalleryImageCleaning saved = galleryRepositoryCleaning.save(image);
        return withFullUrls(saved);
    }

    public void reorderImages(List<Long> orderedIds) {
        for (int i = 0; i < orderedIds.size(); i++) {
            Long id = orderedIds.get(i);
            try {
                GalleryImageCleaning image = galleryRepositoryCleaning.findById(id)
                        .orElseThrow(() -> new RuntimeException("Image not found"));
                image.setDisplayOrder(i);
                image.setUpdatedAt(LocalDateTime.now());
                galleryRepositoryCleaning.save(image);
            } catch (RuntimeException e) {
                System.err.println("⚠️ Error reordering image " + id + ": " + e.getMessage());
            }
        }
    }

    // ========================================
    // DELETE
    // ========================================

    public void deleteImage(Long id) throws IOException {
        GalleryImageCleaning image = galleryRepositoryCleaning.findById(id)
                .orElseThrow(() -> new RuntimeException("Image not found with id: " + id));

        System.out.println("\n🗑️ Eliminando imagen ID: " + id);

        try {
            String smallKey = image.getUrlSmall();
            if (smallKey != null && !smallKey.isEmpty()) {
                // De "gallery/cleaning/uuid-small.webp" extraemos "uuid"
                String[] parts = smallKey.split("/");
                String fileName = parts[parts.length - 1];
                String uuid = fileName.split("-")[0];

                // Eliminar las 3 versiones
                s3Service.deleteProcessedImage(uuid, "gallery/cleaning");
                System.out.println("✅ 3 versiones eliminadas de S3");
            }
        } catch (Exception e) {
            System.err.println("⚠️ Error eliminando de S3: " + e.getMessage());
        }

        galleryRepositoryCleaning.delete(image);
        System.out.println("✅ Imagen eliminada de BD\n");
    }

    public void deleteMultipleImages(List<Long> ids) {
        for (Long id : ids) {
            try {
                deleteImage(id);
            } catch (Exception e) {
                System.err.println("⚠️ Error borrando imagen " + id + ": " + e.getMessage());
            }
        }
    }

    // ========================================
    // UTILITY
    // ========================================

    public long countByCategory(String category) {
        return galleryRepositoryCleaning.findByCategory(category).size();
    }

    public long countActive() {
        return galleryRepositoryCleaning.findByIsActiveTrue().size();
    }
}