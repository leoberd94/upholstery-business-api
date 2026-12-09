package com.fechup.interfaces;

import com.fechup.modelos.GalleryImageCleaning;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GalleryRepositoryCleaning extends JpaRepository<GalleryImageCleaning, Long> {

    // Buscar por categoría
    List<GalleryImageCleaning> findByCategory(String category);

    // Buscar solo imágenes activas
    List<GalleryImageCleaning> findByIsActiveTrue();

    // Buscar por categoría y activas, ordenadas
    List<GalleryImageCleaning> findByCategoryAndIsActiveTrueOrderByDisplayOrderAsc(String category);

    // Buscar todas ordenadas por displayOrder y fecha
    List<GalleryImageCleaning> findAllByOrderByDisplayOrderAscCreatedAtDesc();

    // Buscar activas ordenadas por displayOrder y fecha
    List<GalleryImageCleaning> findByIsActiveTrueOrderByDisplayOrderAscCreatedAtDesc();

    // Buscar activas ordenadas solo por displayOrder
    List<GalleryImageCleaning> findByIsActiveTrueOrderByDisplayOrderAsc();

    // ✅ CORREGIDO: GalleryImageCar → GalleryImageCleaning
    @Query("SELECT DISTINCT g.category FROM GalleryImageCleaning g ORDER BY g.category")
    List<String> findDistinctCategories();
}