package com.fechup.interfaces;

import com.fechup.modelos.GalleryImageFurniture;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GalleryRepositoryFurniture extends JpaRepository<GalleryImageFurniture, Long> {

    // Buscar por categoría
    List<GalleryImageFurniture> findByCategory(String category);

    // Buscar solo imágenes activas
    List<GalleryImageFurniture> findByIsActiveTrue();

    // Buscar por categoría y activas, ordenadas
    List<GalleryImageFurniture> findByCategoryAndIsActiveTrueOrderByDisplayOrderAsc(String category);

    // Buscar todas ordenadas por displayOrder y fecha
    List<GalleryImageFurniture> findAllByOrderByDisplayOrderAscCreatedAtDesc();

    // Buscar activas ordenadas por displayOrder y fecha
    List<GalleryImageFurniture> findByIsActiveTrueOrderByDisplayOrderAscCreatedAtDesc();

    // Buscar activas ordenadas solo por displayOrder
    List<GalleryImageFurniture> findByIsActiveTrueOrderByDisplayOrderAsc();

    // Obtener categorías únicas
    @Query("SELECT DISTINCT g.category FROM GalleryImageFurniture g ORDER BY g.category")
    List<String> findDistinctCategories();
}