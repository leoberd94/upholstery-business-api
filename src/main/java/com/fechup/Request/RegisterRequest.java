package com.fechup.Request;

import com.fechup.modelos.Role;
import jakarta.persistence.Column;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor

public class RegisterRequest {

    private int id;

    private String name;

    private String email;

    private String password;



}
