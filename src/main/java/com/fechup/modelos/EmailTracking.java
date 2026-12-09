package com.fechup.modelos;


import jakarta.persistence.*;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


import java.time.LocalDateTime;

@Entity
@Table(name = "email_tracking")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmailTracking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String trackingToken;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DocumentTypeEnum documentType;

    @Column(nullable = false)
    private Long documentId;

    @Column(nullable = false)
    private String recipientEmail;

    @Column(nullable = false)
    private String subject;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private EmailStatus status = EmailStatus.PENDING;

    private LocalDateTime sentAt;
    private LocalDateTime openedAt;
    private LocalDateTime clickedAt;
    private LocalDateTime bouncedAt;

    @Column(nullable = false)
    @Builder.Default
    private Integer openCount = 0;

    @Column(nullable = false)
    @Builder.Default
    private Integer clickCount = 0;

    private String userAgent;
    private String ipAddress;

    // ⭐ NUEVO CAMPO: Para guardar la URL que fue clickeada
    @Column(columnDefinition = "TEXT")
    private String lastClickedUrl;

    @Column(columnDefinition = "TEXT")
    private String errorMessage;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    /**
     * Marca el email como abierto
     */
    public void markAsOpened(String userAgent, String ipAddress) {
        if (openedAt == null) {
            openedAt = LocalDateTime.now();
            status = EmailStatus.OPENED;
        }
        openCount++;
        this.userAgent = userAgent;
        this.ipAddress = ipAddress;
    }

    /**
     * Marca el email como clickeado CON URL específica (3 parámetros)
     */
    public void markAsClicked(String clickedUrl, String userAgent, String ipAddress) {
        if (clickedAt == null) {
            clickedAt = LocalDateTime.now();
            status = EmailStatus.CLICKED;
        }
        clickCount++;
        this.lastClickedUrl = clickedUrl;  // ⭐ Guardar la URL clickeada
        this.userAgent = userAgent;
        this.ipAddress = ipAddress;
    }

    /**
     * Marca el email como clickeado SIN URL específica (2 parámetros - SOBRECARGA)
     */
    public void markAsClicked(String userAgent, String ipAddress) {
        markAsClicked("unknown", userAgent, ipAddress);
    }

    /**
     * Marca el email como enviado
     */
    public void markAsSent() {
        sentAt = LocalDateTime.now();
        status = EmailStatus.SENT;
    }

    /**
     * Marca el email como rebotado
     */
    public void markAsBounced(String errorMessage) {
        bouncedAt = LocalDateTime.now();
        status = EmailStatus.BOUNCED;
        this.errorMessage = errorMessage;
    }


}

