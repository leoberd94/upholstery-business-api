package com.fechup.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.IOException;
import java.util.UUID;

@Service
public class AmazonS3Service {

    @Value("${aws.s3.bucket-name}")
    private String s3BucketName;

    @Value("${aws.s3.region}")
    private String region;

    private final S3Client s3Client;

    public AmazonS3Service(S3Client s3Client) {
        this.s3Client = s3Client;
        System.out.println("✅ Amazon S3 Service inicializado v2");
        System.out.println("📦 Bucket: " + s3BucketName);
        System.out.println("🌎 Region: " + region);
    }

    /**
     * Sube un archivo normal (sin procesamiento)
     */
    public String uploadFile(MultipartFile file, String folderPrefix) throws IOException {
        String originalFilename = file.getOriginalFilename();
        String extension = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            extension = originalFilename.substring(originalFilename.lastIndexOf("."));
        }
        String uniqueFileName = UUID.randomUUID().toString() + extension;

        if (!folderPrefix.endsWith("/")) {
            folderPrefix += "/";
        }
        String objectKey = folderPrefix + uniqueFileName;

        try {
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(s3BucketName)
                    .key(objectKey)
                    .contentType(file.getContentType())
                    .contentLength(file.getSize())
                    .cacheControl("public, max-age=31536000, immutable")
                    .build();

            s3Client.putObject(
                    putObjectRequest,
                    RequestBody.fromInputStream(file.getInputStream(), file.getSize()));

            System.out.println("✅ Archivo subido a S3: " + objectKey);
            return objectKey;

        } catch (S3Exception e) {
            System.err.println("❌ Error al subir archivo a S3: " + e.getMessage());
            throw new IOException("Fallo la subida a AWS S3: " + e.getMessage(), e);
        }
    }

    /**
     * ⭐ NUEVO: Sube bytes directamente a S3 (usado por ImageProcessingService)
     *
     * @param fileBytes   Array de bytes de la imagen procesada
     * @param key         Clave S3 completa (ej: "gallery/car/uuid-small.webp")
     * @param contentType Tipo MIME (ej: "image/webp")
     */
    public void uploadFileBytes(byte[] fileBytes, String key, String contentType) throws IOException {
        try {
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(s3BucketName)
                    .key(key)
                    .contentType(contentType)
                    .contentLength((long) fileBytes.length)
                    .cacheControl("public, max-age=31536000, immutable") // ⭐ Cache agresivo
                    .build();

            s3Client.putObject(putObjectRequest, RequestBody.fromBytes(fileBytes));

            System.out.println("✅ Subido a S3: " + key + " (" + (fileBytes.length / 1024) + " KB)");

        } catch (S3Exception e) {
            System.err.println("❌ Error de S3: " + e.awsErrorDetails().errorMessage());
            throw new IOException("Error uploading to S3: " + e.getMessage(), e);
        }
    }

    /**
     * Elimina un archivo de S3
     */
    public void deleteFile(String objectKey) {
        try {
            DeleteObjectRequest deleteObjectRequest = DeleteObjectRequest.builder()
                    .bucket(s3BucketName)
                    .key(objectKey)
                    .build();

            s3Client.deleteObject(deleteObjectRequest);

            System.out.println("✅ Objeto S3 eliminado: " + objectKey);

        } catch (S3Exception e) {
            System.err.println("❌ Error al eliminar objeto de S3: " + e.getMessage());
        }
    }

    /**
     * Elimina las 3 versiones de una imagen procesada
     *
     * @param uuid         UUID base del archivo (sin sufijo)
     * @param folderPrefix Carpeta (ej: "gallery/car")
     */
    public void deleteProcessedImage(String uuid, String folderPrefix) {
        if (!folderPrefix.endsWith("/")) {
            folderPrefix += "/";
        }

        String[] suffixes = { "small", "medium", "large" };
        // Intentar eliminar ambos formatos (.webp y .jpg)
        String[] extensions = { ".webp", ".jpg" };

        for (String suffix : suffixes) {
            for (String ext : extensions) {
                String objectKey = folderPrefix + uuid + "-" + suffix + ext;
                deleteFile(objectKey);
            }
        }
    }
}