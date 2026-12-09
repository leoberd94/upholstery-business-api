package com.fechup.controller;

import com.fechup.modelos.FormularioCotizacion;
import com.fechup.service.QuoteService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/quotes")
//@CrossOrigin(origins = "http://localhost:4200")
public class QuoteController {
    @Autowired
    private QuoteService quoteService;

    // Crear cotización (RECIBE TODOS LOS DATOS DEL FORMULARIO)
    @PostMapping
    public ResponseEntity<Map<String, Object>> createQuote(@RequestBody FormularioCotizacion quote) {
        try {
            FormularioCotizacion savedQuote = quoteService.createQuote(quote);
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Quote created successfully");
            response.put("quoteId", savedQuote.getId());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    // Subir imágenes
    @PostMapping("/upload-images")
    public ResponseEntity<Map<String, Object>> uploadImages(
            @RequestParam("images") MultipartFile[] files) {
        try {
            List<String> imageUrls = quoteService.uploadImages(files);
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("imageUrls", imageUrls);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    // Obtener todas las cotizaciones
    @GetMapping
    public ResponseEntity<List<FormularioCotizacion>> getAllQuotes() {
        return ResponseEntity.ok(quoteService.getAllQuotes());
    }

    // Obtener cotización por ID
    @GetMapping("/{id}")
    public ResponseEntity<FormularioCotizacion> getQuoteById(@PathVariable Long id) {
        FormularioCotizacion quote = quoteService.getQuoteById(id);
        if (quote != null) {
            return ResponseEntity.ok(quote);
        }
        return ResponseEntity.notFound().build();
    }

    // READ - Obtener por estado
    @GetMapping("/status/{status}")
    public ResponseEntity<List<FormularioCotizacion>> getQuotesByStatus(@PathVariable String status) {
        return ResponseEntity.ok(quoteService.getQuotesByStatus(status));
    }

    // UPDATE - Actualizar cotización completa
    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> updateQuote(
            @PathVariable Long id,
            @RequestBody FormularioCotizacion quote) {
        try {
            FormularioCotizacion updatedQuote = quoteService.updateQuote(id, quote);
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Quote updated successfully");
            response.put("quote", updatedQuote);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    // UPDATE - Actualizar solo estado
    @PatchMapping("/{id}/status")
    public ResponseEntity<FormularioCotizacion> updateQuoteStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> statusMap) {
        try {
            String status = statusMap.get("status");
            FormularioCotizacion updatedQuote = quoteService.updateQuoteStatus(id, status);
            return ResponseEntity.ok(updatedQuote);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }
    // DELETE - Eliminar por ID
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteQuote(@PathVariable Long id) {
        try {
            quoteService.deleteQuote(id);
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Quote deleted successfully");
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
        }
    }

    // DELETE - Eliminar múltiples
    @PostMapping("/delete-multiple")
    public ResponseEntity<Map<String, Object>> deleteMultipleQuotes(
            @RequestBody Map<String, List<Long>> request) {
        try {
            List<Long> ids = request.get("ids");
            quoteService.deleteMultipleQuotes(ids);
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", ids.size() + " quotes deleted successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }
}
