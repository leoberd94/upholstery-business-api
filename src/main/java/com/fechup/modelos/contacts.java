package com.fechup.modelos;


import com.sun.tools.attach.AgentInitializationException;
import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Entity
@Data
@Table(name = "Contacts")
public class contacts {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column(nullable = false)
    private String nombre;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private String phone;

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


    @Column(nullable = false, columnDefinition = "TEXT")
    private String mensaje;



    @Column(nullable = false)
    private String status = "NEW"; // NEW, READ, REPLIED, CLOSED

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}
