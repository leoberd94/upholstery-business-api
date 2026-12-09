package com.fechup.service;

import net.coobird.thumbnailator.Thumbnails;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Servicio de procesamiento de imágenes.
 * 
 * ESTRATEGIA (por bug SIGSEGV en webp-imageio decoder):
 * - JPEG/PNG entrantes → ImageIO.read (nativo Java) → Thumbnailator → WebP
 * output (encoder funciona OK)
 * - WebP entrantes → Se suben directo a S3 sin decodificar (el decoder crashea
 * en Linux)
 */
@Service
public class ImageProcessingService {

    @Autowired
    private AmazonS3Service s3Service;

    // Configuración de tamaños responsive
    private static final int SIZE_SMALL = 480; // Móvil
    private static final int SIZE_MEDIUM = 768; // Tablet
    private static final int SIZE_LARGE = 1200; // Desktop

    private static final double WEBP_QUALITY = 0.85; // 85% calidad

    /**
     * Procesa una imagen y genera 3 versiones optimizadas.
     */
    public Map<String, String> processAndUploadImage(MultipartFile file, String folder) throws IOException {
        String contentType = file.getContentType();
        boolean isWebP = contentType != null && contentType.contains("webp");

        if (isWebP) {
            return uploadWebPDirectly(file, folder);
        } else {
            return processToWebP(file, folder);
        }
    }

    /**
     * Igual que processAndUploadImage pero también retorna metadata
     */
    public Map<String, Object> processAndUploadImageWithMetadata(MultipartFile file, String folder) throws IOException {
        String contentType = file.getContentType();
        boolean isWebP = contentType != null && contentType.contains("webp");

        if (isWebP) {
            return uploadWebPDirectlyWithMetadata(file, folder);
        } else {
            return processToWebPWithMetadata(file, folder);
        }
    }

    // ===============================================
    // WebP INPUT: Subir directamente sin decodificar
    // (evita SIGSEGV en el decoder nativo)
    // ===============================================

    private Map<String, String> uploadWebPDirectly(MultipartFile file, String folder) throws IOException {
        String baseFileName = UUID.randomUUID().toString();
        byte[] originalBytes = file.getBytes();

        Map<String, String> urls = new HashMap<>();

        String[] sizes = { "small", "medium", "large" };
        for (String size : sizes) {
            String key = folder + "/" + baseFileName + "-" + size + ".webp";
            s3Service.uploadFileBytes(originalBytes, key, "image/webp");
            urls.put(size, key);
        }

        System.out.println("✅ WebP subido directamente (ya optimizado): " + baseFileName);
        System.out.println("   Tamaño: " + (originalBytes.length / 1024) + " KB x3 versiones");

        return urls;
    }

    private Map<String, Object> uploadWebPDirectlyWithMetadata(MultipartFile file, String folder) throws IOException {
        String baseFileName = UUID.randomUUID().toString();
        byte[] originalBytes = file.getBytes();

        Map<String, String> urls = new HashMap<>();
        Map<String, Long> sizes = new HashMap<>();

        String[] sizeNames = { "small", "medium", "large" };
        for (String size : sizeNames) {
            String key = folder + "/" + baseFileName + "-" + size + ".webp";
            s3Service.uploadFileBytes(originalBytes, key, "image/webp");
            urls.put(size, key);
            sizes.put(size, (long) originalBytes.length);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("urls", urls);
        result.put("sizes", sizes);
        result.put("outputFormat", "webp");

        // No podemos leer dimensiones de WebP sin el decoder nativo
        Map<String, Integer> dimensions = new HashMap<>();
        dimensions.put("width", 0);
        dimensions.put("height", 0);
        result.put("dimensions", dimensions);

        System.out.println("✅ WebP subido directamente (ya optimizado): " + baseFileName);
        System.out.println("   Tamaño: " + (originalBytes.length / 1024) + " KB x3 versiones");

        return result;
    }

    // ===============================================
    // JPEG/PNG INPUT: Procesar → Redimensionar → WebP
    // (el ENCODER WebP funciona correctamente)
    // ===============================================

    private Map<String, String> processToWebP(MultipartFile file, String folder) throws IOException {
        String baseFileName = UUID.randomUUID().toString();

        BufferedImage originalImage = ImageIO.read(file.getInputStream());
        if (originalImage == null) {
            throw new IOException("No se pudo leer la imagen. Formato no soportado.");
        }

        Map<String, String> urls = new HashMap<>();

        // Generar y subir versión SMALL (480px)
        byte[] smallWebP = convertToWebP(originalImage, SIZE_SMALL);
        String smallKey = folder + "/" + baseFileName + "-small.webp";
        s3Service.uploadFileBytes(smallWebP, smallKey, "image/webp");
        urls.put("small", smallKey);

        // Generar y subir versión MEDIUM (768px)
        byte[] mediumWebP = convertToWebP(originalImage, SIZE_MEDIUM);
        String mediumKey = folder + "/" + baseFileName + "-medium.webp";
        s3Service.uploadFileBytes(mediumWebP, mediumKey, "image/webp");
        urls.put("medium", mediumKey);

        // Generar y subir versión LARGE (1200px)
        byte[] largeWebP = convertToWebP(originalImage, SIZE_LARGE);
        String largeKey = folder + "/" + baseFileName + "-large.webp";
        s3Service.uploadFileBytes(largeWebP, largeKey, "image/webp");
        urls.put("large", largeKey);

        System.out.println("✅ Imagen convertida a WebP: " + baseFileName);
        System.out.println("   Small:  " + (smallWebP.length / 1024) + " KB");
        System.out.println("   Medium: " + (mediumWebP.length / 1024) + " KB");
        System.out.println("   Large:  " + (largeWebP.length / 1024) + " KB");

        return urls;
    }

    private Map<String, Object> processToWebPWithMetadata(MultipartFile file, String folder) throws IOException {
        String baseFileName = UUID.randomUUID().toString();

        BufferedImage originalImage = ImageIO.read(file.getInputStream());
        if (originalImage == null) {
            throw new IOException("No se pudo leer la imagen. Formato no soportado.");
        }

        int originalWidth = originalImage.getWidth();
        int originalHeight = originalImage.getHeight();

        Map<String, String> urls = new HashMap<>();
        Map<String, Long> sizes = new HashMap<>();

        // Small
        byte[] smallWebP = convertToWebP(originalImage, SIZE_SMALL);
        String smallKey = folder + "/" + baseFileName + "-small.webp";
        s3Service.uploadFileBytes(smallWebP, smallKey, "image/webp");
        urls.put("small", smallKey);
        sizes.put("small", (long) smallWebP.length);

        // Medium
        byte[] mediumWebP = convertToWebP(originalImage, SIZE_MEDIUM);
        String mediumKey = folder + "/" + baseFileName + "-medium.webp";
        s3Service.uploadFileBytes(mediumWebP, mediumKey, "image/webp");
        urls.put("medium", mediumKey);
        sizes.put("medium", (long) mediumWebP.length);

        // Large
        byte[] largeWebP = convertToWebP(originalImage, SIZE_LARGE);
        String largeKey = folder + "/" + baseFileName + "-large.webp";
        s3Service.uploadFileBytes(largeWebP, largeKey, "image/webp");
        urls.put("large", largeKey);
        sizes.put("large", (long) largeWebP.length);

        Map<String, Object> result = new HashMap<>();
        result.put("urls", urls);
        result.put("sizes", sizes);
        result.put("outputFormat", "webp");

        Map<String, Integer> dimensions = new HashMap<>();
        dimensions.put("width", originalWidth);
        dimensions.put("height", originalHeight);
        result.put("dimensions", dimensions);

        System.out.println("✅ Imagen convertida a WebP: " + baseFileName);
        System.out.println("   Original: " + originalWidth + "x" + originalHeight + "px");
        System.out.println("   Small:  " + (smallWebP.length / 1024) + " KB");
        System.out.println("   Medium: " + (mediumWebP.length / 1024) + " KB");
        System.out.println("   Large:  " + (largeWebP.length / 1024) + " KB");

        return result;
    }

    /**
     * Redimensiona una BufferedImage y la convierte a WebP optimizado.
     * Usa el ENCODER de webp-imageio (que funciona correctamente en Linux).
     */
    private byte[] convertToWebP(BufferedImage image, int maxWidth) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        int originalWidth = image.getWidth();
        int originalHeight = image.getHeight();

        int targetWidth = maxWidth;
        int targetHeight = (int) ((double) originalHeight / originalWidth * maxWidth);

        // No hacer upscale si la imagen es más pequeña
        if (originalWidth < maxWidth) {
            targetWidth = originalWidth;
            targetHeight = originalHeight;
        }

        Thumbnails.of(image)
                .size(targetWidth, targetHeight)
                .outputFormat("webp")
                .outputQuality(WEBP_QUALITY)
                .toOutputStream(output);

        return output.toByteArray();
    }
}
