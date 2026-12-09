package com.fechup.interfaces;

import com.fechup.modelos.GalleryImageBote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;


@Repository
public interface GalleryImageRepositoriBote extends JpaRepository<GalleryImageBote, Long> {

    // Buscar por categoría
    List<GalleryImageBote> findByCategory(String category);

    // Buscar solo imágenes activas
    List<GalleryImageBote> findByIsActiveTrue();

    // Buscar por categoría y activas
    List<GalleryImageBote> findByCategoryAndIsActiveTrueOrderByDisplayOrderAsc(String category);

    // Buscar todas ordenadas
    List<GalleryImageBote> findAllByOrderByDisplayOrderAscCreatedAtDesc();

    // Buscar activas ordenadas
    List<GalleryImageBote> findByIsActiveTrueOrderByDisplayOrderAscCreatedAtDesc();

    // ✅ CORREGIDO: GalleryImageBoat → GalleryImageBote
    @Query("SELECT DISTINCT g.category FROM GalleryImageBote g ORDER BY g.category")
    List<String> findDistinctCategories();

    List<GalleryImageBote> findByIsActiveTrueOrderByDisplayOrderAsc();
}

