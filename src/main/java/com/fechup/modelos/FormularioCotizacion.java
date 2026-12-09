package com.fechup.modelos;
import jakarta.persistence.*;
import lombok.Data;


import java.time.LocalDateTime;
import java.util.List;


@Entity
@Data
@Table(name = "quotes")
public class FormularioCotizacion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private String phone;

    @Column(nullable = false)
    private String address;

    @Column(nullable = false)
    private String city;

    @Column(nullable = false)
    private String state;

    @Column(nullable = false)
    private String zipCode;

    @Column(nullable = false)
    private String serviceType;

    @Column(nullable = true)  // O simplemente quita "nullable = false"
    private String utmSource;

    @Column(nullable = true)
    private String utmMedium;

    @Column(nullable = true)
    private String utmCampaing;

    @Column(nullable = true)
    private String utmTerm;

    @Column(nullable = true)
    private String utmContent;

    // Campos opcionales según el servicio
    private String boatBrand;
    private String boatModel;
    private Integer boatYear;
    private Integer boatLength;
    private String carBrand;
    private String carModel;
    private Integer carYear;
    private Integer numberOfSeats;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(columnDefinition = "TEXT")
    private String additionalComments;

    @ElementCollection
    @CollectionTable(name = "quote_images", joinColumns = @JoinColumn(name = "quote_id"))
    @Column(name = "image_url")
    private List<String> images;

    @Column(nullable = false)
    private String status = "PENDING"; // PENDING, PROCESSING, COMPLETED

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();



    // Getters y Setters
    // Constructor vacío
    // Constructor con parámetros


}
