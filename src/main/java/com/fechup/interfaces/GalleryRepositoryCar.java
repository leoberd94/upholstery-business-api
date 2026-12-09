package com.fechup.interfaces;

import com.fechup.modelos.GalleryImageCar;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
@Repository

public interface GalleryRepositoryCar extends JpaRepository<GalleryImageCar,Long> {
    // Buscar por categoría
    List<GalleryImageCar> findByCategory(String category);

    // Buscar solo imágenes activas
    List<GalleryImageCar> findByIsActiveTrue();

    // Buscar por categoría y activas
    List<GalleryImageCar> findByCategoryAndIsActiveTrueOrderByDisplayOrderAsc(String category);

    // Buscar todas ordenadas
    List<GalleryImageCar> findAllByOrderByDisplayOrderAscCreatedAtDesc();

    // Buscar activas ordenadas
    List<GalleryImageCar> findByIsActiveTrueOrderByDisplayOrderAscCreatedAtDesc();

    // Obtener categorías únicas
    @Query("SELECT DISTINCT g.category FROM GalleryImageCar g ORDER BY g.category")
    List<String> findDistinctCategories();

    List<GalleryImageCar> findByIsActiveTrueOrderByDisplayOrderAsc();
}
