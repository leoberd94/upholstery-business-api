package com.fechup.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CustomerResponse {

    private Long id;
    private String nameCustomer;
    private String emailCustomer;
    private String phone;
    private String companyName;

    // Address information
    private String addressLine1;
    private String addressLine2;
    private String city;
    private String state;
    private String zipCode;
    private String country;

    // Tax information
    private String taxId;

    // Additional information
    private String notes;
    private Boolean active;

    // Audit fields
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Statistics (optional - can be populated when needed)
    private Integer totalEstimates;
    private Integer totalInvoices;
    private Integer pendingInvoices;
}
