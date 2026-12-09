package com.fechup.controller;

import com.fechup.Request.LoginRequest;
import com.fechup.jwt.JwtService;
import com.fechup.modelos.Administrador;
import com.fechup.interfaces.repository;
import com.fechup.modelos.Role;
import org.springframework.beans.factory.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;


import java.util.*;

@RestController
@RequestMapping("/Administrador")

public class AdminController {

    @Autowired
    private repository repo;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;


    /**
     * 🔐 LOGIN - Autenticación de administrador
     */
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> request) {
        String email = request.get("email");
        String password = request.get("password");

        System.out.println("📥 Login attempt: " + email);

        Optional<Administrador> adminOpt = repo.findByEmail(email);

        if (adminOpt.isEmpty()) {
            System.out.println("❌ Email not found: " + email);
            return ResponseEntity.status(401).body(
                    Map.of("error", "Credenciales incorrectas")
            );
        }

        Administrador admin = adminOpt.get();

        // Verificar contraseña encriptada
        if (!passwordEncoder.matches(password, admin.getPassword())) {
            System.out.println("❌ Invalid password for: " + email);
            return ResponseEntity.status(401).body(
                    Map.of("error", "Credenciales incorrectas")
            );
        }

        // Generar JWT
        UserDetails userDetails = User.builder()
                .username(admin.getEmail())
                .password(admin.getPassword())
                .authorities(Collections.singletonList(new SimpleGrantedAuthority("ROLE_ADMIN")))
                .build();

        String token = jwtService.generateToken(userDetails);

        Map<String, Object> adminData = new HashMap<>();
        adminData.put("id", admin.getId());
        adminData.put("name", admin.getName());
        adminData.put("email", admin.getEmail());

        Map<String, Object> response = new HashMap<>();
        response.put("token", token);
        response.put("admin", adminData);

        System.out.println("✅ Login successful: " + admin.getName());

        return ResponseEntity.ok(response);
    }

    /**
     * 🏓 PING - Revisar conexión
     */
    @GetMapping("/ping")
    public ResponseEntity<String> index(){
        return ResponseEntity.ok("Conectado");
    }

    /**
     * 📋 LISTAR - Obtener todos los administradores
     */
    @GetMapping("/listar")
    public ResponseEntity<List<Administrador>> getAdministrador() {
        List<Administrador> admins = repo.findAll();
        if (admins.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(admins);
    }

    /**
     * ➕ CREAR - Nuevo administrador
     * 🔥 LA CONTRASEÑA SIEMPRE SE ENCRIPTA AUTOMÁTICAMENTE
     */
    @PostMapping("/crear")
    public ResponseEntity<?> post(@RequestBody Administrador admin) {
        System.out.println("📝 Creando administrador: " + admin.getEmail());

        // Validar que el email no exista
        if (repo.findByEmail(admin.getEmail()).isPresent()) {
            System.out.println("⚠️ Email ya existe: " + admin.getEmail());
            return ResponseEntity.status(400).body(
                    Map.of("error", "El email ya está registrado")
            );
        }

        // 🔥 ENCRIPTAR LA CONTRASEÑA ANTES DE GUARDAR
        String plainPassword = admin.getPassword();
        admin.setPassword(passwordEncoder.encode(plainPassword));

        // Si no se envió el role, asignar ADMIN por defecto
        if (admin.getRole() == null) {
            admin.setRole(Role.ADMIN);
        }

        repo.save(admin);

        System.out.println("✅ Administrador creado: " + admin.getName());

        return ResponseEntity.status(201).body(
                Map.of(
                        "message", "Administrador creado correctamente",
                        "admin", Map.of(
                                "id", admin.getId(),
                                "name", admin.getName(),
                                "email", admin.getEmail(),
                                "role", admin.getRole()
                        )
                )
        );
    }

    /**
     * ✏️ EDITAR - Actualizar administrador
     * 🔥 SI SE ENVÍA PASSWORD, SE ENCRIPTA AUTOMÁTICAMENTE
     */
    @PutMapping("/editar/{id}")
    public ResponseEntity<?> update(@PathVariable Long id, @RequestBody Administrador administrador) {
        System.out.println("✏️ Editando administrador ID: " + id);

        Optional<Administrador> optionalAdmin = repo.findById(id);

        if (optionalAdmin.isEmpty()) {
            System.out.println("❌ Administrador no encontrado: " + id);
            return ResponseEntity.status(404).body(
                    Map.of("error", "Administrador no encontrado")
            );
        }

        Administrador updateAdmin = optionalAdmin.get();

        // Actualizar nombre y email
        if (administrador.getName() != null) {
            updateAdmin.setName(administrador.getName());
        }

        if (administrador.getEmail() != null) {
            // Verificar que el nuevo email no esté en uso por otro admin
            Optional<Administrador> existingEmail = repo.findByEmail(administrador.getEmail());
            if (existingEmail.isPresent() && existingEmail.get().getId() != id) {
                return ResponseEntity.status(400).body(
                        Map.of("error", "El email ya está en uso")
                );
            }
            updateAdmin.setEmail(administrador.getEmail());
        }

        // 🔥 SI SE ENVÍA PASSWORD, ENCRIPTARLA AUTOMÁTICAMENTE
        if (administrador.getPassword() != null && !administrador.getPassword().isEmpty()) {
            System.out.println("🔐 Actualizando contraseña para: " + updateAdmin.getEmail());
            updateAdmin.setPassword(passwordEncoder.encode(administrador.getPassword()));
        }

        repo.save(updateAdmin);

        System.out.println("✅ Administrador editado: " + updateAdmin.getName());

        return ResponseEntity.ok(
                Map.of(
                        "message", "Administrador editado correctamente",
                        "admin", Map.of(
                                "id", updateAdmin.getId(),
                                "name", updateAdmin.getName(),
                                "email", updateAdmin.getEmail()
                        )
                )
        );
    }

    /**
     * 🗑️ ELIMINAR - Borrar administrador
     */
    @DeleteMapping("/delete/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        System.out.println("🗑️ Eliminando administrador ID: " + id);

        Optional<Administrador> optionalAdmin = repo.findById(id);

        if (optionalAdmin.isEmpty()) {
            System.out.println("❌ Administrador no encontrado: " + id);
            return ResponseEntity.status(404).body(
                    Map.of("error", "Administrador no encontrado")
            );
        }

        repo.delete(optionalAdmin.get());

        System.out.println("✅ Administrador eliminado");

        return ResponseEntity.ok(
                Map.of("message", "Administrador eliminado correctamente")
        );
    }

    /**
     * 🔄 CAMBIAR CONTRASEÑA - Con validación de contraseña actual
     */
    @PutMapping("/cambiar-password")
    public ResponseEntity<?> changePassword(@RequestBody Map<String, String> request) {
        String email = request.get("email");
        String currentPassword = request.get("currentPassword");
        String newPassword = request.get("newPassword");

        System.out.println("🔄 Cambio de contraseña para: " + email);

        // Validar datos
        if (email == null || currentPassword == null || newPassword == null) {
            return ResponseEntity.badRequest().body(
                    Map.of("error", "Email, contraseña actual y nueva contraseña son requeridos")
            );
        }

        Optional<Administrador> adminOpt = repo.findByEmail(email);

        if (adminOpt.isEmpty()) {
            return ResponseEntity.status(404).body(
                    Map.of("error", "Administrador no encontrado")
            );
        }

        Administrador admin = adminOpt.get();

        // Verificar contraseña actual
        if (!passwordEncoder.matches(currentPassword, admin.getPassword())) {
            System.out.println("❌ Contraseña actual incorrecta");
            return ResponseEntity.status(401).body(
                    Map.of("error", "Contraseña actual incorrecta")
            );
        }

        // 🔥 ENCRIPTAR NUEVA CONTRASEÑA
        admin.setPassword(passwordEncoder.encode(newPassword));
        repo.save(admin);

        System.out.println("✅ Contraseña cambiada exitosamente");

        return ResponseEntity.ok(
                Map.of("message", "Contraseña actualizada exitosamente")
        );
    }

    /**
     * 🔧 RESET PASSWORD - Para migrar contraseñas existentes sin encriptar
     * ⚠️ USAR SOLO UNA VEZ para actualizar datos antiguos
     */
    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(@RequestBody Map<String, String> request) {
        String email = request.get("email");
        String newPassword = request.get("newPassword");

        System.out.println("🔧 Reset de contraseña para: " + email);

        if (email == null || newPassword == null) {
            return ResponseEntity.badRequest().body(
                    Map.of("error", "Email y nueva contraseña son requeridos")
            );
        }

        Optional<Administrador> adminOpt = repo.findByEmail(email);

        if (adminOpt.isEmpty()) {
            return ResponseEntity.status(404).body(
                    Map.of("error", "Administrador no encontrado")
            );
        }

        Administrador admin = adminOpt.get();

        // 🔥 FORZAR NUEVA CONTRASEÑA ENCRIPTADA (sin validar la anterior)
        admin.setPassword(passwordEncoder.encode(newPassword));
        repo.save(admin);

        System.out.println("✅ Contraseña reseteada exitosamente");

        return ResponseEntity.ok(
                Map.of("message", "Contraseña reseteada exitosamente")
        );
    }
}
