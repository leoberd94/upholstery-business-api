package com.fechup.service;

import com.fechup.interfaces.ContactRepository;
import com.fechup.modelos.contacts;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ContactService {
    @Autowired
    private EmailService emailService;
    @Autowired
    private ContactRepository contactRepository;

    // Crear nuevo mensaje de contacto
    public contacts createContact(contacts contact) {
        contact.setStatus("NEW");
        contacts savedContact = contactRepository.save(contact);
        // ⭐ AGREGAR ESTAS LÍNEAS
        try {
            emailService.notificarNuevoContacto(savedContact);
        } catch (Exception e) {
            log.error("⚠️ Error enviando notificación de contacto: {}", e.getMessage());
        }

        return savedContact;
    }




    // Obtener todos los mensajes
    public List<contacts> getAllContacts() {
        return contactRepository.findAllByOrderByCreatedAtDesc();
    }

    // Obtener mensaje por ID
    public contacts getContactById(Long id) {
        return contactRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Contact not found with id: " + id));
    }

    // Obtener mensajes por estado
    public List<contacts> getContactsByStatus(String status) {
        return contactRepository.findByStatus(status);
    }

    // Actualizar estado del mensaje
    public contacts updateContactStatus(Long id, String status) {
        contacts contact = getContactById(id);
        contact.setStatus(status);
        return contactRepository.save(contact);
    }

    // Actualizar contacto completo
    public contacts updateContact(Long id, contacts contactDetails) {
        contacts contact = getContactById(id);

        contact.setNombre(contactDetails.getNombre());
        contact.setEmail(contactDetails.getEmail());
        contact.setPhone(contactDetails.getPhone());
        contact.setMensaje(contactDetails.getMensaje());

        if (contactDetails.getStatus() != null) {
            contact.setStatus(contactDetails.getStatus());
        }

        return contactRepository.save(contact);
    }

    // ⭐ ELIMINAR MENSAJE - CORREGIDO
    public void deleteContact(Long id) {
        contacts contact = getContactById(id);
        contactRepository.delete(contact);
    }

    // ⭐ ELIMINAR MÚLTIPLES MENSAJES - CORREGIDO
    public void deleteMultipleContacts(List<Long> ids) {
        contactRepository.deleteAllById(ids);
    }

    // ⭐ CONTAR MENSAJES NUEVOS - CORREGIDO
    public long countNewMessages() {
        return contactRepository.findByStatus("NEW").size();
    }
}