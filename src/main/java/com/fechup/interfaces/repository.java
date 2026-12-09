package com.fechup.interfaces;

import com.fechup.modelos.Administrador;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface repository extends JpaRepository<Administrador ,Long> {
        Optional<Administrador> findByName(String name);

    Optional<Administrador> findByEmail(String email);

}
