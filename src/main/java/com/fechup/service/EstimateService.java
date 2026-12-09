package com.fechup.service;

import com.fechup.Request.EstimateRequest;
import com.fechup.Request.InvoiceRequest;
import com.fechup.Request.LineItemRequest;
import com.fechup.Request.SendEmailRequest;
import com.fechup.interfaces.CustomerRepository;
import com.fechup.interfaces.EstimateRepository;
import com.fechup.interfaces.InvoiceRepository;
import com.fechup.interfaces.LineItemRepository;
import com.fechup.modelos.Customer;
import com.fechup.modelos.Estimate;
import com.fechup.modelos.EstimateStatus;
import com.fechup.modelos.LineItem;
import com.fechup.response.CustomerResponse;
import com.fechup.response.EmailTrackingResponse;
import com.fechup.response.EstimateResponse;
import com.fechup.response.InvoiceResponse;
import com.fechup.response.LineItemResponse;
import com.fechup.service.InvoiceService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Slf4j // ✅ Agregado para logs
@Service
@RequiredArgsConstructor
public class EstimateService {

    private final EstimateRepository estimateRepository;
    private final CustomerRepository customerRepository;
    private final LineItemRepository lineItemRepository;
    private final InvoiceRepository invoiceRepository; // ✅ Agregado
    private final InvoiceService invoiceService; // ✅ Agregado
    private final com.fechup.config.InvoiceConfigProperties invoiceConfig; // ✅ Inyectado

    @Autowired(required = false)
    private EmailService emailService;

    // ==========================================
    // TODOS TUS MÉTODOS EXISTENTES (SIN CAMBIOS)
    // ==========================================

    @Transactional
    public EstimateResponse createEstimate(EstimateRequest request) {
        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new RuntimeException("Customer not found"));

        Estimate estimate = Estimate.builder()
                .estimateNumber(generateEstimateNumber())
                .customer(customer)
                .status(EstimateStatus.DRAFT)
                .issueDate(request.getIssueDate())
                .expiryDate(request.getExpiryDate())
                .notes(request.getNotes())
                .terms(request.getTerms())
                .build();

        if (request.getLineItems() != null && !request.getLineItems().isEmpty()) {
            for (int i = 0; i < request.getLineItems().size(); i++) {
                LineItemRequest itemReq = request.getLineItems().get(i);

                if (itemReq == null) {
                    continue;
                }

                LineItem item = LineItem.builder()
                        .description(itemReq.getDescription())
                        .quantity(itemReq.getQuantity())
                        .unitPrice(itemReq.getUnitPrice())
                        .discount(itemReq.getDiscount() != null ? itemReq.getDiscount() : java.math.BigDecimal.ZERO)
                        .taxRate(itemReq.getTaxRate() != null ? itemReq.getTaxRate() : java.math.BigDecimal.ZERO)
                        .itemOrder(i)
                        .build();

                estimate.addLineItem(item);
            }
        }

        estimate.calculateTotals();
        applyProcessingFee(estimate);
        estimate = estimateRepository.save(estimate);

        return toResponse(estimate);
    }

    @Transactional
    public EstimateResponse updateEstimate(Long id, EstimateRequest request) {
        Estimate estimate = estimateRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Estimate not found"));

        if (estimate.getStatus() != EstimateStatus.DRAFT) {
            throw new RuntimeException("Can only update draft estimates");
        }

        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new RuntimeException("Customer not found"));

        estimate.setCustomer(customer);
        estimate.setIssueDate(request.getIssueDate());
        estimate.setExpiryDate(request.getExpiryDate());
        estimate.setNotes(request.getNotes());
        estimate.setTerms(request.getTerms());

        if (estimate.getLineItems() == null) {
            estimate.setLineItems(new ArrayList<>());
        }

        estimate.getLineItems().clear();
        lineItemRepository.flush();

        if (request.getLineItems() != null && !request.getLineItems().isEmpty()) {
            for (int i = 0; i < request.getLineItems().size(); i++) {
                LineItemRequest itemReq = request.getLineItems().get(i);

                if (itemReq == null) {
                    continue;
                }

                LineItem item = LineItem.builder()
                        .description(itemReq.getDescription())
                        .quantity(itemReq.getQuantity())
                        .unitPrice(itemReq.getUnitPrice())
                        .discount(itemReq.getDiscount() != null ? itemReq.getDiscount() : java.math.BigDecimal.ZERO)
                        .taxRate(itemReq.getTaxRate() != null ? itemReq.getTaxRate() : java.math.BigDecimal.ZERO)
                        .itemOrder(i)
                        .build();
                estimate.addLineItem(item);
            }
        }

        estimate.calculateTotals();
        applyProcessingFee(estimate);
        estimate = estimateRepository.save(estimate);

        return toResponse(estimate);
    }

    @Transactional(readOnly = true)
    public EstimateResponse getEstimate(Long id) {
        Estimate estimate = estimateRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Estimate not found"));
        return toResponse(estimate);
    }

    @Transactional(readOnly = true)
    public EstimateResponse getEstimateByNumber(String estimateNumber) {
        Estimate estimate = estimateRepository.findByEstimateNumber(estimateNumber)
                .orElseThrow(() -> new RuntimeException("Estimate not found"));
        return toResponse(estimate);
    }

    @Transactional(readOnly = true)
    public EstimateResponse getEstimateByToken(String token) {
        Estimate estimate = estimateRepository.findByTrackingToken(token)
                .orElseThrow(() -> new RuntimeException("Estimate not found"));
        return toResponse(estimate);
    }

    @Transactional(readOnly = true)
    public List<EstimateResponse> getAllEstimates() {
        return estimateRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<EstimateResponse> getEstimatesByCustomer(Long customerId) {
        return estimateRepository.findByCustomerId(customerId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<EstimateResponse> getEstimatesByStatus(EstimateStatus status) {
        return estimateRepository.findByStatus(status).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public EstimateResponse markAsViewed(String token) {
        Estimate estimate = estimateRepository.findByTrackingToken(token)
                .orElseThrow(() -> new RuntimeException("Estimate not found"));

        if (estimate.getViewedAt() == null) {
            estimate.setViewedAt(LocalDateTime.now());
            if (estimate.getStatus() == EstimateStatus.SENT) {
                estimate.setStatus(EstimateStatus.VIEWED);
            }
            estimate = estimateRepository.save(estimate);
        }

        return toResponse(estimate);
    }

    @Transactional
    public EstimateResponse acceptEstimate(String token) {
        Estimate estimate = estimateRepository.findByTrackingToken(token)
                .orElseThrow(() -> new RuntimeException("Estimate not found"));

        if (estimate.getStatus() == EstimateStatus.EXPIRED) {
            throw new RuntimeException("Estimate has expired");
        }

        estimate.setAcceptedAt(LocalDateTime.now());
        estimate.setStatus(EstimateStatus.ACCEPTED);
        estimate = estimateRepository.save(estimate);

        return toResponse(estimate);
    }

    @Transactional
    public EstimateResponse rejectEstimate(String token, String reason) {
        Estimate estimate = estimateRepository.findByTrackingToken(token)
                .orElseThrow(() -> new RuntimeException("Estimate not found"));

        estimate.setRejectedAt(LocalDateTime.now());
        estimate.setRejectionReason(reason);
        estimate.setStatus(EstimateStatus.REJECTED);
        estimate = estimateRepository.save(estimate);

        return toResponse(estimate);
    }

    @Transactional
    public EstimateResponse duplicateEstimate(Long id) {
        Estimate original = estimateRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Estimate not found"));

        Estimate duplicate = Estimate.builder()
                .estimateNumber(generateEstimateNumber())
                .customer(original.getCustomer())
                .status(EstimateStatus.DRAFT)
                .issueDate(LocalDate.now())
                .expiryDate(original.getExpiryDate() != null ? original.getExpiryDate() : LocalDate.now().plusDays(15))
                .notes(original.getNotes())
                .terms(original.getTerms())
                .build();

        if (original.getLineItems() != null) {
            for (LineItem item : original.getLineItems()) {
                LineItem newItem = LineItem.builder()
                        .description(item.getDescription())
                        .quantity(item.getQuantity())
                        .unitPrice(item.getUnitPrice())
                        .discount(item.getDiscount())
                        .taxRate(item.getTaxRate())
                        .itemOrder(item.getItemOrder())
                        .build();
                duplicate.addLineItem(newItem);
            }
        }

        duplicate.calculateTotals();
        applyProcessingFee(duplicate);

        duplicate = estimateRepository.save(duplicate);
        return toResponse(duplicate);
    }

    @Transactional
    public void checkAndUpdateExpiredEstimates() {
        List<Estimate> expiredEstimates = estimateRepository
                .findExpiredEstimates(EstimateStatus.SENT, LocalDate.now());

        expiredEstimates.addAll(estimateRepository
                .findExpiredEstimates(EstimateStatus.VIEWED, LocalDate.now()));

        expiredEstimates.forEach(estimate -> {
            estimate.setStatus(EstimateStatus.EXPIRED);
            estimateRepository.save(estimate);
        });
    }

    @Transactional
    public void deleteEstimate(Long id) {
        Estimate estimate = estimateRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Estimate not found"));

        estimateRepository.delete(estimate);
    }

    @Transactional
    public EmailTrackingResponse sendEstimateEmail(Long estimateId, SendEmailRequest request) {
        Estimate estimate = estimateRepository.findById(estimateId)
                .orElseThrow(() -> new RuntimeException("Estimate not found"));

        if (emailService == null) {
            throw new RuntimeException("Email service is not configured");
        }

        if (request.getRecipientEmail() == null || request.getRecipientEmail().isEmpty()) {
            request.setRecipientEmail(estimate.getCustomer().getEmailCustomer());
        }

        if (request.getSubject() == null || request.getSubject().isEmpty()) {
            request.setSubject("Estimate #" + estimate.getEstimateNumber());
        }

        return emailService.sendEstimate(estimateId, request);
    }

    // ==========================================
    // ✅ NUEVOS MÉTODOS PARA CONVERTIR A INVOICE
    // ==========================================
    @Transactional
    public InvoiceResponse convertToInvoiceByToken(String token) { // ✅ Nombre diferente
        log.info("🔄 Iniciando conversión de Estimate con token {} a Invoice", token);

        Estimate estimate = estimateRepository.findByTrackingToken(token)
                .orElseThrow(() -> new RuntimeException("Estimate not found with token: " + token));

        if (estimate.getStatus() != EstimateStatus.ACCEPTED) {
            throw new RuntimeException(
                    "Only ACCEPTED estimates can be converted to invoices. Current status: " +
                            estimate.getStatus());
        }

        if (invoiceRepository.existsBySourceEstimateId(estimate.getId())) {
            throw new RuntimeException(
                    "This estimate has already been converted to an invoice");
        }

        InvoiceRequest invoiceRequest = InvoiceRequest.builder()
                .customerId(estimate.getCustomer().getId())
                .estimateId(estimate.getId())
                .issueDate(LocalDate.now())
                .dueDate(LocalDate.now().plusDays(30))
                .notes(estimate.getNotes())
                .terms(estimate.getTerms())
                .build();

        InvoiceResponse invoice = invoiceService.createInvoice(invoiceRequest);

        log.info("✅ Invoice {} creado desde Estimate {}",
                invoice.getInvoiceNumber(),
                estimate.getEstimateNumber());

        // ✅ NUEVO: Enviar email automático al cliente cuando acepta y se genera la
        // factura
        if (emailService != null) {
            try {
                SendEmailRequest emailRequest = new SendEmailRequest();
                emailRequest.setRecipientEmail(estimate.getCustomer().getEmailCustomer());
                emailRequest.setSubject("Your invoice is ready!");

                emailService.sendInvoice(invoice.getId(), emailRequest);
                log.info("📧 Email de invoice enviado automáticamente por aceptación pública a: {}",
                        estimate.getCustomer().getEmailCustomer());
            } catch (Exception e) {
                log.error("⚠️ Error al enviar email automático de invoice tras aceptación pública: {}", e.getMessage());
                // No lanzamos excepción para no romper el flujo del cliente, pero lo logueamos
            }
        }

        return invoice;
    }

    /**
     * Convertir un estimate a invoice
     * Usa el InvoiceService.createInvoice() que ya maneja la conversión
     */
    @Transactional
    public InvoiceResponse convertToInvoice(Long estimateId, LocalDate dueDate) {
        log.info("🔄 Iniciando conversión de Estimate {} a Invoice", estimateId);

        // 1. Verificar que el estimate existe y está ACCEPTED
        Estimate estimate = estimateRepository.findById(estimateId)
                .orElseThrow(() -> new RuntimeException("Estimate not found with id: " + estimateId));

        if (estimate.getStatus() != EstimateStatus.ACCEPTED) {
            throw new RuntimeException(
                    "Only ACCEPTED estimates can be converted to invoices. Current status: " +
                            estimate.getStatus());
        }

        // 2. Verificar que no se haya convertido antes
        if (invoiceRepository.existsBySourceEstimateId(estimateId)) {
            throw new RuntimeException(
                    "This estimate has already been converted to an invoice");
        }

        // 3. Crear InvoiceRequest usando los datos del estimate
        InvoiceRequest invoiceRequest = InvoiceRequest.builder()
                .customerId(estimate.getCustomer().getId())
                .estimateId(estimateId) // ✅ Esto hace que InvoiceService copie los line items
                .issueDate(LocalDate.now())
                .dueDate(dueDate != null ? dueDate : LocalDate.now().plusDays(30))
                .notes(estimate.getNotes())
                .terms(estimate.getTerms())
                .build();

        // 4. Usar InvoiceService.createInvoice() que ya maneja todo
        // Esto automáticamente:
        // - Copia los line items
        // - Calcula totales
        // - Aplica processing fee
        // - Marca estimate como CONVERTED
        InvoiceResponse invoice = invoiceService.createInvoice(invoiceRequest);

        log.info("✅ Invoice {} creado desde Estimate {}",
                invoice.getInvoiceNumber(),
                estimate.getEstimateNumber());

        if (emailService != null) {
            try {
                SendEmailRequest emailRequest = new SendEmailRequest();
                emailRequest.setRecipientEmail(estimate.getCustomer().getEmailCustomer());
                emailRequest.setSubject("Your invoice is ready!");

                emailService.sendInvoice(invoice.getId(), emailRequest);
                log.info("📧 Email de invoice enviado automáticamente a: {}",
                        estimate.getCustomer().getEmailCustomer());
            } catch (Exception e) {
                log.error("⚠️ Error al enviar email automático de invoice: {}", e.getMessage());
                // No lanzar excepción - el invoice ya está creado
            }
        }
        return invoice;
    }

    /**
     * Verificar si un estimate ya fue convertido a invoice
     */
    @Transactional(readOnly = true)
    public boolean isEstimateConverted(Long estimateId) {
        return invoiceRepository.existsBySourceEstimateId(estimateId);
    }

    /**
     * Obtener el invoice creado desde un estimate
     */
    @Transactional(readOnly = true)
    public InvoiceResponse getInvoiceFromEstimate(Long estimateId) {
        List<com.fechup.modelos.Invoice> invoices = invoiceRepository.findBySourceEstimateId(estimateId);

        if (invoices.isEmpty()) {
            throw new RuntimeException("No invoice found for estimate id: " + estimateId);
        }

        // Normalmente solo habrá 1, pero por si acaso tomamos el primero
        return invoiceService.toResponse(invoices.get(0));
    }

    /**
     * Marcar estimate como CONVERTED (ya lo hace InvoiceService, pero por si acaso)
     */
    @Transactional
    public void markAsConverted(Long estimateId) {
        Estimate estimate = estimateRepository.findById(estimateId)
                .orElseThrow(() -> new RuntimeException("Estimate not found"));

        estimate.setStatus(EstimateStatus.CONVERTED);
        estimateRepository.save(estimate);
    }

    // ==========================================
    // ✅ MÉTODO PARA APLICAR PROCESING FEE (3%)
    // ==========================================
    private void applyProcessingFee(Estimate estimate) {
        if (!invoiceConfig.isIncludeProcessingFee()) {
            return;
        }

        if (estimate.getTotal() == null || estimate.getTotal().compareTo(java.math.BigDecimal.ZERO) <= 0) {
            return;
        }

        // Guardar total original
        estimate.setSubtotalBeforeFee(estimate.getTotal());

        // Calcular fee (3%)
        java.math.BigDecimal processingFee = estimate.getTotal()
                .multiply(invoiceConfig.getProcessingFeeRate())
                .setScale(2, java.math.RoundingMode.HALF_UP);

        // Sumar al total
        java.math.BigDecimal newTotal = estimate.getTotal().add(processingFee)
                .setScale(2, java.math.RoundingMode.HALF_UP);

        estimate.setTotal(newTotal);

        log.info("✅ Processing fee aplicado a Estimate: {} -> Total final: {}", processingFee, newTotal);
    }

    // ==========================================
    // MÉTODOS PRIVADOS (SIN CAMBIOS)
    // ==========================================

    private String generateEstimateNumber() {
        String prefix = "EST-" + LocalDate.now().getYear() + "-";
        String lastNumber = estimateRepository.findLastEstimateNumber(prefix);

        int nextNumber = 1;
        if (lastNumber != null) {
            String numberPart = lastNumber.substring(prefix.length());
            nextNumber = Integer.parseInt(numberPart) + 1;
        }

        return prefix + String.format("%04d", nextNumber);
    }

    private EstimateResponse toResponse(Estimate estimate) {
        java.math.BigDecimal rate = java.math.BigDecimal.ONE;
        if (invoiceConfig.isIncludeProcessingFee()) {
            rate = java.math.BigDecimal.ONE.add(invoiceConfig.getProcessingFeeRate());
        }

        CustomerResponse customerResponse = CustomerResponse.builder()
                .id(estimate.getCustomer().getId())
                .nameCustomer(estimate.getCustomer().getNameCustomer())
                .emailCustomer(estimate.getCustomer().getEmailCustomer())
                .phone(estimate.getCustomer().getPhone())
                .companyName(estimate.getCustomer().getCompanyName())
                .build();

        List<LineItemResponse> lineItemResponses = new ArrayList<>();
        if (estimate.getLineItems() != null) {
            final java.math.BigDecimal finalRate = rate;
            lineItemResponses = estimate.getLineItems().stream()
                    .map(item -> LineItemResponse.builder()
                            .id(item.getId())
                            .description(item.getDescription())
                            .quantity(item.getQuantity())
                            .unitPrice((item.getUnitPrice() != null ? item.getUnitPrice() : java.math.BigDecimal.ZERO)
                                    .multiply(finalRate).setScale(2, java.math.RoundingMode.HALF_UP))
                            .discount(item.getDiscount() != null ? item.getDiscount() : java.math.BigDecimal.ZERO)
                            .taxRate(item.getTaxRate() != null ? item.getTaxRate() : java.math.BigDecimal.ZERO)
                            .subtotal((item.getSubtotal() != null ? item.getSubtotal() : java.math.BigDecimal.ZERO)
                                    .multiply(finalRate).setScale(2, java.math.RoundingMode.HALF_UP))
                            .total((item.getTotal() != null ? item.getTotal() : java.math.BigDecimal.ZERO)
                                    .multiply(finalRate).setScale(2, java.math.RoundingMode.HALF_UP))
                            .itemOrder(item.getItemOrder())
                            .build())
                    .collect(Collectors.toList());
        }

        return EstimateResponse.builder()
                .id(estimate.getId())
                .estimateNumber(estimate.getEstimateNumber())
                .customer(customerResponse)
                .status(estimate.getStatus().name())
                .issueDate(estimate.getIssueDate())
                .expiryDate(estimate.getExpiryDate())
                .lineItems(lineItemResponses)
                .subtotal((estimate.getSubtotal() != null ? estimate.getSubtotal() : java.math.BigDecimal.ZERO)
                        .multiply(rate).setScale(2, java.math.RoundingMode.HALF_UP))
                .taxAmount((estimate.getTaxAmount() != null ? estimate.getTaxAmount() : java.math.BigDecimal.ZERO)
                        .multiply(rate).setScale(2, java.math.RoundingMode.HALF_UP))
                .discountAmount((estimate.getDiscountAmount() != null ? estimate.getDiscountAmount()
                        : java.math.BigDecimal.ZERO).multiply(rate).setScale(2, java.math.RoundingMode.HALF_UP))
                .total(estimate.getTotal() != null ? estimate.getTotal() : java.math.BigDecimal.ZERO)
                .notes(estimate.getNotes())
                .terms(estimate.getTerms())
                .sentAt(estimate.getSentAt())
                .viewedAt(estimate.getViewedAt())
                .acceptedAt(estimate.getAcceptedAt())
                .rejectedAt(estimate.getRejectedAt())
                .rejectionReason(estimate.getRejectionReason())
                .trackingToken(estimate.getTrackingToken())
                .createdAt(estimate.getCreatedAt())
                .updatedAt(estimate.getUpdatedAt())
                .build();
    }
}