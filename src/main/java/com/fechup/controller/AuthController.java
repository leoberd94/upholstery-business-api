package com.fechup.controller;

import com.fechup.Request.RegisterRequest;
import com.fechup.jwt.AuthResponse;
import com.fechup.Request.LoginRequest;
import com.fechup.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/auth")

public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping(value = "login")
    public ResponseEntity<AuthResponse> login(@RequestBody LoginRequest loginRequest){
       return ResponseEntity.ok(authService.login(loginRequest));
   }

   @PostMapping(value = "register")
    public ResponseEntity<AuthResponse> register(@RequestBody RegisterRequest registerRequest){
       return ResponseEntity.ok(authService.register(registerRequest));
   }

}
