package com.fechup.controller;

import com.fechup.modelos.GalleryImageBote;
import com.fechup.service.GalleryServiceBote;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/gallery/boat")
public class GalleryControllerBote {

    @Autowired
    private GalleryServiceBote galleryServiceBote;

    // ============================================
    // CREATE - Subir una imagen
    // ============================================
    @PostMapping("/upload")
    public ResponseEntity<Map<String, Object>> uploadImage(
            @RequestParam("image") MultipartFile file,
            @RequestParam("title") String title,
            @RequestParam("category") String category) {

        Map<String, Object> response = new HashMap<>();

        try {
            GalleryImageBote savedImage = galleryServiceBote.uploadImage(file, title, category);

            response.put("success", true);
            response.put("message", "Image uploaded successfully");
            response.put("id", savedImage.getId());
            response.put("url", savedImage.getUrl());
            response.put("image", savedImage);

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);

        } catch (IOException e) {
            response.put("success", false);
            response.put("message", "Error uploading file: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    // ============================================
    // CREATE - Subir múltiples imágenes
    // ============================================
    @PostMapping("/upload-multiple")
    public ResponseEntity<Map<String, Object>> uploadMultipleImages(
            @RequestParam("files") MultipartFile[] files,
            @RequestParam("titles") String[] titles,
            @RequestParam("categories") String[] categories) {

        Map<String, Object> response = new HashMap<>();

        try {
            if (files.length != titles.length || files.length != categories.length) {
                response.put("success", false);
                response.put("message", "Number of files, titles, and categories must match");
                return ResponseEntity.badRequest().body(response);
            }

            List<GalleryImageBote> uploadedImages = galleryServiceBote.uploadMultipleImages(files, titles, categories);

            response.put("success", true);
            response.put("message", files.length + " images uploaded successfully");
            response.put("images", uploadedImages);

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);

        } catch (IOException e) {
            response.put("success", false);
            response.put("message", "Error uploading files: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    // ============================================
    // READ - Obtener todas las imágenes
    // ============================================
    @GetMapping
    public ResponseEntity<List<GalleryImageBote>> getAllImages() {
        try {
            List<GalleryImageBote> images = galleryServiceBote.getAllImages();
            return ResponseEntity.ok(images);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // ============================================
    // READ - Obtener solo activas
    // ============================================
    @GetMapping("/active")
    public ResponseEntity<List<GalleryImageBote>> getActiveImages() {
        try {
            List<GalleryImageBote> images = galleryServiceBote.getActiveImages();
            return ResponseEntity.ok(images);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // ============================================
    // READ - Obtener por categoría
    // ============================================
    @GetMapping("/category/{category}")
    public ResponseEntity<List<GalleryImageBote>> getImagesByCategory(@PathVariable String category) {
        try {
            List<GalleryImageBote> images = galleryServiceBote.getImagesByCategory(category);
            return ResponseEntity.ok(images);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // ============================================
    // READ - Obtener por ID
    // ============================================
    @GetMapping("/{id}")
    public ResponseEntity<GalleryImageBote> getImageById(@PathVariable Long id) {
        try {
            GalleryImageBote image = galleryServiceBote.getImageById(id);
            return ResponseEntity.ok(image);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // ============================================
    // READ - Obtener categorías
    // ============================================
    @GetMapping("/categories")
    public ResponseEntity<List<String>> getCategories() {
        try {
            List<String> categories = galleryServiceBote.getCategories();
            return ResponseEntity.ok(categories);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // ============================================
    // UPDATE - Actualizar imagen
    // ============================================
    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> updateImage(
            @PathVariable Long id,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Integer displayOrder) {

        Map<String, Object> response = new HashMap<>();

        try {
            GalleryImageBote updatedImage = galleryServiceBote.updateImage(id, title, category, displayOrder);

            response.put("success", true);
            response.put("message", "Image updated successfully");
            response.put("image", updatedImage);

            return ResponseEntity.ok(response);

        } catch (RuntimeException e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }
    }

    // ============================================
    // UPDATE - Activar/Desactivar
    // ============================================
    @PatchMapping("/{id}/toggle-active")
    public ResponseEntity<GalleryImageBote> toggleActive(@PathVariable Long id) {
        try {
            GalleryImageBote image = galleryServiceBote.toggleActive(id);
            return ResponseEntity.ok(image);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // ============================================
    // UPDATE - Reordenar imágenes
    // ============================================
    @PutMapping("/reorder")
    public ResponseEntity<Map<String, Object>> reorderImages(@RequestBody Map<String, List<Long>> request) {

        Map<String, Object> response = new HashMap<>();

        try {
            List<Long> orderedIds = request.get("orderedIds");

            if (orderedIds == null || orderedIds.isEmpty()) {
                response.put("success", false);
                response.put("message", "orderedIds cannot be empty");
                return ResponseEntity.badRequest().body(response);
            }

            galleryServiceBote.reorderImages(orderedIds);

            response.put("success", true);
            response.put("message", "Images reordered successfully");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Error reordering images: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    // ============================================
    // DELETE - Eliminar imagen
    // ============================================
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteImage(@PathVariable Long id) {

        Map<String, Object> response = new HashMap<>();

        try {
            galleryServiceBote.deleteImage(id);

            response.put("success", true);
            response.put("message", "Image deleted successfully");

            return ResponseEntity.ok(response);

        } catch (RuntimeException e) {
            response.put("success", false);
            response.put("message", "Image not found");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);

        } catch (IOException e) {
            response.put("success", false);
            response.put("message", "Error deleting file: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    // ============================================
    // DELETE - Eliminar múltiples
    // ============================================
    @PostMapping("/delete-multiple")
    public ResponseEntity<Map<String, Object>> deleteMultipleImages(@RequestBody Map<String, List<Long>> request) {

        Map<String, Object> response = new HashMap<>();

        try {
            List<Long> ids = request.get("ids");

            if (ids == null || ids.isEmpty()) {
                response.put("success", false);
                response.put("message", "ids cannot be empty");
                return ResponseEntity.badRequest().body(response);
            }

            galleryServiceBote.deleteMultipleImages(ids);

            response.put("success", true);
            response.put("message", ids.size() + " images deleted successfully");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Error deleting images: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }
}
