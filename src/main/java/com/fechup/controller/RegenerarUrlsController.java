package com.fechup.controller;


import com.fechup.interfaces.GalleryImageRepositoriBote;
import com.fechup.interfaces.GalleryRepositoryCar;
import com.fechup.interfaces.GalleryRepositoryCleaning;
import com.fechup.interfaces.GalleryRepositoryFurniture;
import com.fechup.modelos.GalleryImageBote;
import com.fechup.modelos.GalleryImageCar;
import com.fechup.modelos.GalleryImageCleaning;
import com.fechup.modelos.GalleryImageFurniture;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/urls")
public class RegenerarUrlsController {

    @Autowired
    private GalleryImageRepositoriBote repoBote;

    @Autowired
    private GalleryRepositoryCar repoCar;

    @Autowired
    private GalleryRepositoryCleaning repoCleaning;

    @Autowired
    private GalleryRepositoryFurniture repoFurniture;

    /**
     * Regenera URLs firmadas para todas las galerías
     */
    @PostMapping("/regenerate-all")
    public ResponseEntity<Map<String, Object>> regenerateAllUrls() {
        Map<String, Object> response = new HashMap<>();
        int totalRegenerated = 0;

        try {
            // Regenerar botes
            totalRegenerated += regenerateGallery(repoBote.findAll(), "gallery/boat");

            // Regenerar carros
            totalRegenerated += regenerateGallery(repoCar.findAll(), "gallery/car");

            // Regenerar limpieza
            totalRegenerated += regenerateGallery(repoCleaning.findAll(), "gallery/cleaning");

            // Regenerar muebles
            totalRegenerated += regenerateGallery(repoFurniture.findAll(), "gallery/furniture");

            response.put("success", true);
            response.put("totalRegenerated", totalRegenerated);
            response.put("message", "URLs regeneradas exitosamente");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("error", e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    private int regenerateGallery(List<?> images, String folder) {
        int count = 0;

        for (Object img : images) {
            try {
                String currentUrl = null;
                Long id = null;

                // Extraer URL e ID según el tipo
                if (img instanceof GalleryImageBote) {
                    GalleryImageBote image = (GalleryImageBote) img;
                    currentUrl = image.getUrl();
                    id = image.getId();
                } else if (img instanceof GalleryImageCar) {
                    GalleryImageCar image = (GalleryImageCar) img;
                    currentUrl = image.getUrl();
                    id = image.getId();
                } else if (img instanceof GalleryImageCleaning) {
                    GalleryImageCleaning image = (GalleryImageCleaning) img;
                    currentUrl = image.getUrl();
                    id = image.getId();
                } else if (img instanceof GalleryImageFurniture) {
                    GalleryImageFurniture image = (GalleryImageFurniture) img;
                    currentUrl = image.getUrl();
                    id = image.getId();
                }

                if (currentUrl != null && currentUrl.contains("storage.googleapis.com")) {
                    // Extraer nombre del objeto de la URL
                    String objectName = extractObjectName(currentUrl, folder);

                    // Generar nueva URL firmada

                }

            } catch (Exception e) {
                System.err.println("❌ Error regenerando URL: " + e.getMessage());
            }
        }

        return count;
    }

    private String extractObjectName(String url, String folder) {
        // Extraer: gallery/boat/uuid.jpg de la URL completa
        int folderIndex = url.indexOf(folder);
        if (folderIndex != -1) {
            return url.substring(folderIndex);
        }
        return null;
    }

    private void updateImageUrl(Object image, String newUrl) {
        if (image instanceof GalleryImageBote) {
            GalleryImageBote img = (GalleryImageBote) image;
            img.setUrl(newUrl);
            repoBote.save(img);
        } else if (image instanceof GalleryImageCar) {
            GalleryImageCar img = (GalleryImageCar) image;
            img.setUrl(newUrl);
            repoCar.save(img);
        } else if (image instanceof GalleryImageCleaning) {
            GalleryImageCleaning img = (GalleryImageCleaning) image;
            img.setUrl(newUrl);
            repoCleaning.save(img);
        } else if (image instanceof GalleryImageFurniture) {
            GalleryImageFurniture img = (GalleryImageFurniture) image;
            img.setUrl(newUrl);
            repoFurniture.save(img);
        }
    }
}

