package com.fechup.controller;

import jakarta.validation.Valid;
import com.fechup.modelos.contacts;
import com.fechup.service.ContactService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/contact")
//@CrossOrigin(origins = "http://localHost:4200")
public class ContactController {
    @Autowired
    private ContactService contactService;

    // ============================================
    // CREATE - Enviar mensaje de contacto
    // ============================================
    @PostMapping
    public ResponseEntity<Map<String, Object>> createContact(@Valid @RequestBody contacts contact) {
        try {
            contacts savedContact = contactService.createContact(contact);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Your message has been sent successfully! We'll contact you soon.");
            response.put("contactId", savedContact.getId());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "Error sending message: " + e.getMessage());

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    // ============================================
    // READ - Obtener todos los mensajes
    // ============================================
    @GetMapping
    public ResponseEntity<List<contacts>> getAllContacts() {
        try {
            List<contacts> contacts = contactService.getAllContacts();
            return ResponseEntity.ok(contacts);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // ============================================
    // READ - Obtener mensaje por ID
    // ============================================
    @GetMapping("/{id}")
    public ResponseEntity<contacts> getContactById(@PathVariable Long id) {
        try {
            contacts contact = contactService.getContactById(id);
            return ResponseEntity.ok(contact);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // ============================================
    // READ - Obtener mensajes por estado
    // ============================================
    @GetMapping("/status/{status}")
    public ResponseEntity<List<contacts>> getContactsByStatus(@PathVariable String status) {
        try {
            List<contacts> contacts = contactService.getContactsByStatus(status);
            return ResponseEntity.ok(contacts);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // ============================================
    // READ - Contar mensajes nuevos
    // ============================================
    @GetMapping("/count/new")
    public ResponseEntity<Map<String, Long>> countNewMessages() {
        try {
            long count = contactService.countNewMessages();
            Map<String, Long> response = new HashMap<>();
            response.put("count", count);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // ============================================
    // UPDATE - Actualizar estado del mensaje
    // ============================================
    @PatchMapping("/{id}/status")
    public ResponseEntity<contacts> updateContactStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> statusMap) {
        try {
            String status = statusMap.get("status");
            contacts updatedContact = contactService.updateContactStatus(id, status);
            return ResponseEntity.ok(updatedContact);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // ============================================
    // UPDATE - Actualizar contacto completo
    // ============================================
    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> updateContact(
            @PathVariable Long id,
            @Valid @RequestBody contacts contact) {
        try {
            contacts updatedContact = contactService.updateContact(id, contact);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Contact updated successfully");
            response.put("contact", updatedContact);

            return ResponseEntity.ok(response);

        } catch (RuntimeException e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", e.getMessage());

            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
        }
    }

    // ============================================
    // DELETE - Eliminar mensaje
    // ============================================
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteContact(@PathVariable Long id) {
        try {
            contactService.deleteContact(id);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Contact deleted successfully");

            return ResponseEntity.ok(response);

        } catch (RuntimeException e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", e.getMessage());

            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
        }
}}
