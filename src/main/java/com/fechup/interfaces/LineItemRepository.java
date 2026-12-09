package com.fechup.interfaces;


import com.fechup.modelos.LineItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repositorio para gestionar LineItems (productos/servicios en estimados y facturas)
 */
@Repository
public interface LineItemRepository extends JpaRepository<LineItem, Long> {
    /**
     * Obtiene todos los items de un estimado ordenados por itemOrder
     */
    List<LineItem> findByEstimateIdOrderByItemOrderAsc(Long estimateId);

    /**
     * Obtiene todos los items de una factura ordenados por itemOrder
     */
    List<LineItem> findByInvoiceIdOrderByItemOrderAsc(Long invoiceId);

    /**
     * Elimina todos los items de un estimado
     * Útil cuando se actualiza un estimado y se reemplazan los items
     */
    void deleteByEstimateId(Long estimateId);

    /**
     * Elimina todos los items de una factura
     * Útil cuando se actualiza una factura y se reemplazan los items
     */
    void deleteByInvoiceId(Long invoiceId);

    /**
     * Busca items por descripción (útil para análisis de productos/servicios más vendidos)
     */
    List<LineItem> findByDescriptionContainingIgnoreCase(String description);

    /**
     * Obtiene los productos/servicios más utilizados
     * Retorna una lista de [descripción, cantidad de veces usado]
     */
    @Query("SELECT li.description, COUNT(li) as count " +
            "FROM LineItem li " +
            "GROUP BY li.description " +
            "ORDER BY count DESC")
    List<Object[]> findMostUsedItems();

    /**
     * Obtiene los productos/servicios más rentables
     * Retorna una lista de [descripción, suma total generada]
     */
    @Query("SELECT li.description, SUM(li.total) as totalRevenue " +
            "FROM LineItem li " +
            "WHERE li.invoice IS NOT NULL " +
            "GROUP BY li.description " +
            "ORDER BY totalRevenue DESC")
    List<Object[]> findMostProfitableItems();

    /**
     * Cuenta cuántos items tiene un estimado
     */
    long countByEstimateId(Long estimateId);

    /**
     * Cuenta cuántos items tiene una factura
     */
    long countByInvoiceId(Long invoiceId);

    /**
     * Verifica si un estimado tiene items
     */
    boolean existsByEstimateId(Long estimateId);

    /**
     * Verifica si una factura tiene items
     */
    boolean existsByInvoiceId(Long invoiceId);

    /**
     * Busca items con cantidad mayor a un valor específico
     * Útil para encontrar ventas grandes
     */
    List<LineItem> findByQuantityGreaterThan(Integer quantity);

    /**
     * Obtiene todos los items que pertenecen a estimados de un cliente específico
     */
    @Query("SELECT li FROM LineItem li " +
            "WHERE li.estimate IS NOT NULL " +
            "AND li.estimate.customer.id = :customerId " +
            "ORDER BY li.estimate.createdAt DESC")
    List<LineItem> findByEstimateCustomerId(@Param("customerId") Long customerId);

    /**
     * Obtiene todos los items que pertenecen a facturas de un cliente específico
     */
    @Query("SELECT li FROM LineItem li " +
            "WHERE li.invoice IS NOT NULL " +
            "AND li.invoice.customer.id = :customerId " +
            "ORDER BY li.invoice.createdAt DESC")
    List<LineItem> findByInvoiceCustomerId(@Param("customerId") Long customerId);
}
