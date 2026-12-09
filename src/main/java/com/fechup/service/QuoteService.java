package com.fechup.service;

import com.fechup.Request.CustomerRequest;
import com.fechup.interfaces.CustomerRepository;
import com.fechup.interfaces.QuoteRepository;
import com.fechup.modelos.FormularioCotizacion;
import com.fechup.modelos.Customer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.fechup.service.CustomerService;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class QuoteService {
    @Autowired
    private QuoteRepository quoteRepository;

    @Autowired
    private AmazonS3Service s3Service;

    @Autowired
    private EmailService emailService;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private CustomerService customerService;

    @Value("${aws.s3.bucket-name}")
    private String s3BucketName;

    @Value("${aws.s3.region}")
    private String s3Region;

    private final String S3_BASE_URL_FORMAT = "https://%s.s3.%s.amazonaws.com/";

    // ✅ HELPER METHOD MEJORADO - Construir URL completa
    private String buildFullUrlIfNeeded(String imageUrl) {
        if (imageUrl == null || imageUrl.isEmpty()) {
            return imageUrl;
        }

        // Si ya es una URL completa, retornarla tal cual
        if (imageUrl.startsWith("http://") || imageUrl.startsWith("https://")) {
            return imageUrl;
        }

        // Si es una key de S3, construir la URL completa
        String s3BaseUrl = String.format(S3_BASE_URL_FORMAT, s3BucketName, s3Region);
        return s3BaseUrl + imageUrl;
    }

    // ✅ HELPER METHOD - Transformar quote con URLs completas
    private FormularioCotizacion withFullUrls(FormularioCotizacion quote) {
        if (quote == null) {
            return null;
        }

        if (quote.getImages() != null && !quote.getImages().isEmpty()) {
            List<String> fullUrls = quote.getImages().stream()
                    .map(this::buildFullUrlIfNeeded)
                    .collect(Collectors.toList());
            quote.setImages(fullUrls);
        }
        return quote;
    }

    // ✅ HELPER METHOD NUEVO - Extraer solo las keys de S3 (sin URL completa)
    private String extractS3Key(String imageUrl) {
        if (imageUrl == null || imageUrl.isEmpty()) {
            return imageUrl;
        }

        // Si ya es una key (no tiene http), retornarla tal cual
        if (!imageUrl.startsWith("http://") && !imageUrl.startsWith("https://")) {
            return imageUrl;
        }

        // Si es una URL completa, extraer solo la key
        try {
            String s3BaseUrl = String.format(S3_BASE_URL_FORMAT, s3BucketName, s3Region);
            if (imageUrl.startsWith(s3BaseUrl)) {
                return imageUrl.substring(s3BaseUrl.length());
            }

            // ⭐ FALLBACK MEJORADO: Extraer todo después de amazonaws.com/
            // Esto preserva la estructura de carpetas (quotes/imagen.jpg)
            if (imageUrl.contains("amazonaws.com/")) {
                int startIndex = imageUrl.indexOf("amazonaws.com/") + "amazonaws.com/".length();
                return imageUrl.substring(startIndex);
            }

            // Si nada funciona, retornar la URL original y loggear el problema
            System.err.println("⚠️ No se pudo extraer S3 key de: " + imageUrl);
            return imageUrl;
        } catch (Exception e) {
            System.err.println("⚠️ Error extrayendo S3 key de: " + imageUrl);
            e.printStackTrace();
            return imageUrl;
        }
    }

    // ⭐ NUEVO MÉTODO - Crear o actualizar Customer desde una cotización
    private Customer crearOActualizarCustomer(FormularioCotizacion quote) {
        // 1. Buscar si ya existe un customer con ese email
        Customer customer = customerRepository.findByEmailCustomer(quote.getEmail())
                .orElse(null);

        if (customer != null) {
            // Si existe, actualizar sus datos
            customer.setNameCustomer(quote.getFullName());
            customer.setPhone(quote.getPhone());
            customer.setAddressLine1(quote.getAddress());
            customer.setCity(quote.getCity());
            customer.setState(quote.getState());
            customer.setZipCode(quote.getZipCode());
            customer.setActive(true);

            System.out.println("✅ Actualizando customer existente: " + customer.getEmailCustomer());
        } else {
            // Si no existe, crear uno nuevo
            customer = Customer.builder()
                    .nameCustomer(quote.getFullName())
                    .emailCustomer(quote.getEmail())
                    .phone(quote.getPhone())
                    .addressLine1(quote.getAddress())
                    .city(quote.getCity())
                    .state(quote.getState())
                    .zipCode(quote.getZipCode())
                    .country("United States")
                    .notes("Auto-created from Quote Form (" + quote.getServiceType() + ")")
                    .active(true)
                    .build();

            System.out.println("✅ Creando nuevo customer: " + customer.getEmailCustomer());
        }

        // Guardar y retornar
        return customerRepository.save(customer);
    }

    public FormularioCotizacion createQuote(FormularioCotizacion quote) {
        try {
            // ✅ IMPORTANTE: Asegurar que las imágenes se guarden como keys, no URLs
            if (quote.getImages() != null && !quote.getImages().isEmpty()) {
                List<String> s3Keys = quote.getImages().stream()
                        .map(this::extractS3Key)
                        .collect(Collectors.toList());
                quote.setImages(s3Keys);
            }

            // Guardar quote en la base de datos
            FormularioCotizacion savedQuote = quoteRepository.save(quote);

            // ⭐ NUEVO: Crear o actualizar Customer automáticamente
            try {
                Customer customer = crearOActualizarCustomer(savedQuote);
                System.out.println("✅ Customer procesado desde quote: " + customer.getId());
            } catch (Exception e) {
                System.err.println("⚠️ Error al crear/actualizar customer: " + e.getMessage());
                // No lanzar excepción - permitir que la quote se cree aunque falle el customer
            }

            // Enviar notificaciones por email
            try {
                emailService.notificarNuevaCotizacion(savedQuote);
            } catch (Exception e) {
                System.err.println("⚠️ Error sending email: " + e.getMessage());
            }

            // Retornar con URLs completas para el frontend
            return withFullUrls(savedQuote);

        } catch (Exception e) {
            System.err.println("❌ Error creating quote: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Error creating quote: " + e.getMessage());
        }
    }

    public List<FormularioCotizacion> getAllQuotes() {
        try {
            List<FormularioCotizacion> quotes = quoteRepository.findAllByOrderByCreatedAtDesc();
            // Transformar todas las quotes con URLs completas
            return quotes.stream()
                    .map(this::withFullUrls)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            System.err.println("❌ Error getting all quotes: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Error getting quotes: " + e.getMessage());
        }
    }

    public FormularioCotizacion getQuoteById(Long id) {
        try {
            System.out.println("🔍 Buscando quote con ID: " + id);

            FormularioCotizacion quote = quoteRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Quote not found with id: " + id));

            System.out.println("✅ Quote encontrado: " + quote.getFullName());

            // 🔍 DEBUG: Ver qué imágenes tiene almacenadas
            if (quote.getImages() != null) {
                System.out.println("📸 Imágenes almacenadas en DB:");
                quote.getImages().forEach(img -> System.out.println("  - " + img));
            }

            // Retornar con URLs completas
            FormularioCotizacion result = withFullUrls(quote);

            // 🔍 DEBUG: Ver qué URLs se están generando
            if (result.getImages() != null) {
                System.out.println("🌐 URLs generadas para frontend:");
                result.getImages().forEach(url -> System.out.println("  - " + url));
            }

            return result;

        } catch (Exception e) {
            System.err.println("❌ Error getting quote by ID: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Error getting quote: " + e.getMessage());
        }
    }

    /**
     * Sube imágenes a AWS S3 y retorna las keys (no las URLs completas)
     */
    public List<String> uploadImages(MultipartFile[] files) throws IOException {
        List<String> imageKeys = new ArrayList<>();
        final String S3_QUOTE_FOLDER = "quotes";

        for (MultipartFile file : files) {
            try {
                // Subir archivo y obtener la key
                String objectKey = s3Service.uploadFile(file, S3_QUOTE_FOLDER);
                imageKeys.add(objectKey);
                System.out.println("✅ Imagen subida con key: " + objectKey);
            } catch (Exception e) {
                System.err.println("❌ Error subiendo imagen: " + e.getMessage());
                throw new IOException("Error uploading image: " + e.getMessage());
            }
        }

        // IMPORTANTE: Retornar solo las keys, no las URLs completas
        return imageKeys;
    }

    public List<FormularioCotizacion> getQuotesByStatus(String status) {
        try {
            List<FormularioCotizacion> quotes = quoteRepository.findByStatus(status);
            return quotes.stream()
                    .map(this::withFullUrls)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            System.err.println("❌ Error getting quotes by status: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Error getting quotes by status: " + e.getMessage());
        }
    }

    public FormularioCotizacion updateQuote(Long id, FormularioCotizacion quoteDetails) {
        try {
            FormularioCotizacion quote = quoteRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Quote not found with id: " + id));

            // Actualizar campos principales
            quote.setFullName(quoteDetails.getFullName());
            quote.setEmail(quoteDetails.getEmail());
            quote.setPhone(quoteDetails.getPhone());
            quote.setAddress(quoteDetails.getAddress());
            quote.setCity(quoteDetails.getCity());
            quote.setState(quoteDetails.getState());
            quote.setZipCode(quoteDetails.getZipCode());
            quote.setServiceType(quoteDetails.getServiceType());
            quote.setStatus(quoteDetails.getStatus());

            // Actualizar campos opcionales
            if (quoteDetails.getBoatBrand() != null)
                quote.setBoatBrand(quoteDetails.getBoatBrand());
            if (quoteDetails.getBoatModel() != null)
                quote.setBoatModel(quoteDetails.getBoatModel());
            if (quoteDetails.getBoatYear() != null)
                quote.setBoatYear(quoteDetails.getBoatYear());
            if (quoteDetails.getBoatLength() != null)
                quote.setBoatLength(quoteDetails.getBoatLength());
            if (quoteDetails.getCarBrand() != null)
                quote.setCarBrand(quoteDetails.getCarBrand());
            if (quoteDetails.getCarModel() != null)
                quote.setCarModel(quoteDetails.getCarModel());
            if (quoteDetails.getCarYear() != null)
                quote.setCarYear(quoteDetails.getCarYear());
            if (quoteDetails.getNumberOfSeats() != null)
                quote.setNumberOfSeats(quoteDetails.getNumberOfSeats());
            if (quoteDetails.getDescription() != null)
                quote.setDescription(quoteDetails.getDescription());
            if (quoteDetails.getAdditionalComments() != null)
                quote.setAdditionalComments(quoteDetails.getAdditionalComments());

            // ✅ Actualizar imágenes si vienen en el request
            if (quoteDetails.getImages() != null) {
                // Extraer solo las keys de S3, por si vienen URLs completas
                List<String> s3Keys = quoteDetails.getImages().stream()
                        .map(this::extractS3Key)
                        .collect(Collectors.toList());
                quote.setImages(s3Keys);
            }

            FormularioCotizacion saved = quoteRepository.save(quote);
            System.out.println("✅ Quote actualizado: " + id);

            // ⭐ NUEVO: Actualizar Customer también
            try {
                Customer customer = crearOActualizarCustomer(saved);
                System.out.println("✅ Customer actualizado desde quote: " + customer.getId());
            } catch (Exception e) {
                System.err.println("⚠️ Error al actualizar customer: " + e.getMessage());
            }

            // Retornar con URLs completas
            return withFullUrls(saved);

        } catch (Exception e) {
            System.err.println("❌ Error updating quote: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Error updating quote: " + e.getMessage());
        }
    }

    public FormularioCotizacion updateQuoteStatus(Long id, String status) {
        try {
            FormularioCotizacion quote = quoteRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Quote not found with id: " + id));

            quote.setStatus(status);
            FormularioCotizacion saved = quoteRepository.save(quote);

            System.out.println("✅ Status actualizado para quote " + id + ": " + status);

            return withFullUrls(saved);

        } catch (Exception e) {
            System.err.println("❌ Error updating quote status: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Error updating quote status: " + e.getMessage());
        }
    }

    public void deleteQuote(Long id) {
        try {
            System.out.println("🗑️ Intentando eliminar quote: " + id);

            FormularioCotizacion quote = quoteRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Quote not found with id: " + id));

            // Eliminar imágenes de S3 antes de borrar el quote
            if (quote.getImages() != null && !quote.getImages().isEmpty()) {
                for (String imageUrl : quote.getImages()) {
                    try {
                        // Extraer la key de S3
                        String imageKey = extractS3Key(imageUrl);
                        s3Service.deleteFile(imageKey);
                        System.out.println("✅ Imagen eliminada de S3: " + imageKey);
                    } catch (Exception e) {
                        System.err.println("⚠️ Error borrando imagen en S3: " + e.getMessage());
                    }
                }
            }

            quoteRepository.delete(quote);
            System.out.println("✅ Quote eliminado: " + id);

        } catch (Exception e) {
            System.err.println("❌ Error deleting quote: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Error deleting quote: " + e.getMessage());
        }
    }

    public void deleteMultipleQuotes(List<Long> ids) {
        int successCount = 0;
        int errorCount = 0;

        for (Long id : ids) {
            try {
                deleteQuote(id);
                successCount++;
            } catch (Exception e) {
                errorCount++;
                System.err.println("⚠️ Error borrando quote " + id + ": " + e.getMessage());
            }
        }

        System.out.println("✅ Quotes eliminados: " + successCount + " / " + ids.size());
        if (errorCount > 0) {
            System.err.println("⚠️ Errores: " + errorCount);
        }
    }
}