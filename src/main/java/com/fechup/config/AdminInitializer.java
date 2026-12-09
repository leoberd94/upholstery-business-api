package com.fechup.config;

import com.fechup.interfaces.repository;
import com.fechup.modelos.Administrador;
import com.fechup.modelos.Role;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class AdminInitializer implements CommandLineRunner {

    @Autowired
    private repository repo;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${app.admin.initial-email:admin@example.com}")
    private String initialEmail;

    @Value("${app.admin.initial-password:}")
    private String initialPassword;

    @Override
    public void run(String... args) {
        if (repo.count() > 0) {
            log.info("Ya existen administradores, no se crea ninguno");
            return;
        }
        if (initialPassword.isBlank()) {
            log.warn("No hay administradores y APP_ADMIN_INITIAL_PASSWORD no esta definida: no se creo ninguno");
            return;
        }
        Administrador admin = new Administrador();
        admin.setEmail(initialEmail);
        admin.setName("Super Admin");
        admin.setPassword(passwordEncoder.encode(initialPassword));
        admin.setRole(Role.ADMIN);
        repo.save(admin);
        log.info("Administrador inicial creado: {}", initialEmail);
    }
}