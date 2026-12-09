package com.fechup.service;

import com.fechup.Request.RegisterRequest;
import com.fechup.interfaces.repository;
import com.fechup.jwt.AuthResponse;
import com.fechup.jwt.JwtService;
import com.fechup.modelos.Administrador;
import com.fechup.Request.LoginRequest;
import com.fechup.modelos.Role;
import lombok.*;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Data
@Service
@Builder
@RequiredArgsConstructor
public class AuthService {
    private final repository repo;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authManager;



    // 🔹 Registro de un nuevo administrador
    public AuthResponse register(RegisterRequest request) {
        Administrador admin = Administrador.builder()
                .name(request.getName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(Role.ADMIN) // normalmente ADMIN
                .build();

        repo.save(admin);

        String token = jwtService.generateToken(admin);
        return AuthResponse.builder()
                .token(jwtService.generateToken(admin))
                .build();
    }

    // 🔹 Login existente
    public AuthResponse login(LoginRequest request) {
        // Verificamos usuario y contraseña
        authManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()
                )
        );

        Administrador admin = repo.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        String token = jwtService.generateToken(admin);

        return AuthResponse.builder()
                .token(token)
                .build();
    }
}

