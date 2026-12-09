package com.fechup.service;

import com.fechup.Request.InvoiceRequest;
import com.fechup.Request.LineItemRequest;
import com.fechup.config.InvoiceConfigProperties;
import com.fechup.interfaces.CustomerRepository;
import com.fechup.interfaces.EstimateRepository;
import com.fechup.interfaces.InvoiceRepository;
import com.fechup.interfaces.LineItemRepository;
import com.fechup.modelos.*;
import com.fechup.response.CustomerResponse;
import com.fechup.response.InvoiceResponse;
import com.fechup.response.LineItemResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class InvoiceService {
    private final InvoiceRepository invoiceRepository;
    private final EstimateRepository estimateRepository;
    private final CustomerRepository customerRepository;
    private final LineItemRepository lineItemRepository;
    private final InvoiceConfigProperties invoiceConfig;

    @Transactional
    public InvoiceResponse createInvoice(InvoiceRequest request) {
        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new RuntimeException("Customer not found"));

        Invoice invoice = Invoice.builder()
                .invoiceNumber(generateInvoiceNumber())
                .trackingToken(UUID.randomUUID().toString()) // ✅ GENERAR EXPLÍCITAMENTE
                .publicPaymentToken(UUID.randomUUID().toString())
                .paymentTokenExpiresAt(LocalDateTime.now().plusDays(90))
                .customer(customer)
                .status(InvoiceStatus.DRAFT)
                .issueDate(request.getIssueDate())
                .dueDate(request.getDueDate())
                .notes(request.getNotes())
                .terms(request.getTerms())
                .paidAmount(BigDecimal.ZERO)
                .build();

        // ✅ CASO 1: Si se crea desde un Estimate aceptado
        if (request.getEstimateId() != null) {
            Estimate estimate = estimateRepository.findById(request.getEstimateId())
                    .orElseThrow(() -> new RuntimeException("Estimate not found"));

            if (estimate.getStatus() != EstimateStatus.ACCEPTED) {
                throw new RuntimeException("Can only create invoice from accepted estimates");
            }

            invoice.setSourceEstimate(estimate);

            if (estimate.getLineItems() != null && !estimate.getLineItems().isEmpty()) {
                for (LineItem estimateItem : estimate.getLineItems()) {
                    if (estimateItem == null)
                        continue;

                    LineItem invoiceItem = LineItem.builder()
                            .description(estimateItem.getDescription())
                            .quantity(estimateItem.getQuantity())
                            .unitPrice(estimateItem.getUnitPrice())
                            .discount(estimateItem.getDiscount() != null ? estimateItem.getDiscount() : BigDecimal.ZERO)
                            .taxRate(estimateItem.getTaxRate() != null ? estimateItem.getTaxRate() : BigDecimal.ZERO)
                            .itemOrder(estimateItem.getItemOrder())
                            .build();
                    invoice.addLineItem(invoiceItem);
                }
            }

            estimate.setStatus(EstimateStatus.CONVERTED);
            estimateRepository.save(estimate);

        } else {
            // ✅ CASO 2: Creación manual
            if (request.getLineItems() != null && !request.getLineItems().isEmpty()) {
                for (int i = 0; i < request.getLineItems().size(); i++) {
                    LineItemRequest itemReq = request.getLineItems().get(i);

                    if (itemReq == null)
                        continue;

                    LineItem item = LineItem.builder()
                            .description(itemReq.getDescription())
                            .quantity(itemReq.getQuantity())
                            .unitPrice(itemReq.getUnitPrice())
                            .discount(itemReq.getDiscount() != null ? itemReq.getDiscount() : BigDecimal.ZERO)
                            .taxRate(itemReq.getTaxRate() != null ? itemReq.getTaxRate() : BigDecimal.ZERO)
                            .itemOrder(i)
                            .build();
                    invoice.addLineItem(item);
                }
            }
        }

        invoice.calculateTotals();

        // ✅ NUEVO: Aplicar el 3% automáticamente
        applyProcessingFee(invoice);

        invoice = invoiceRepository.save(invoice);

        return toResponse(invoice);
    }

    @Transactional
    public InvoiceResponse updateInvoice(Long id, InvoiceRequest request) {
        Invoice invoice = invoiceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Invoice not found"));

        if (invoice.getStatus() != InvoiceStatus.DRAFT) {
            throw new RuntimeException("Can only update draft invoices");
        }

        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new RuntimeException("Customer not found"));

        invoice.setCustomer(customer);
        invoice.setIssueDate(request.getIssueDate());
        invoice.setDueDate(request.getDueDate());
        invoice.setNotes(request.getNotes());
        invoice.setTerms(request.getTerms());

        if (invoice.getLineItems() == null) {
            invoice.setLineItems(new ArrayList<>());
        }

        invoice.getLineItems().clear();
        lineItemRepository.flush();

        if (request.getLineItems() != null && !request.getLineItems().isEmpty()) {
            for (int i = 0; i < request.getLineItems().size(); i++) {
                LineItemRequest itemReq = request.getLineItems().get(i);

                if (itemReq == null)
                    continue;

                LineItem item = LineItem.builder()
                        .description(itemReq.getDescription())
                        .quantity(itemReq.getQuantity())
                        .unitPrice(itemReq.getUnitPrice())
                        .discount(itemReq.getDiscount() != null ? itemReq.getDiscount() : BigDecimal.ZERO)
                        .taxRate(itemReq.getTaxRate() != null ? itemReq.getTaxRate() : BigDecimal.ZERO)
                        .itemOrder(i)
                        .build();
                invoice.addLineItem(item);
            }
        }

        invoice.calculateTotals();

        // ✅ NUEVO: Aplicar el 3% automáticamente
        applyProcessingFee(invoice);

        invoice = invoiceRepository.save(invoice);

        return toResponse(invoice);
    }

    @Transactional(readOnly = true)
    public InvoiceResponse getInvoice(Long id) {
        Invoice invoice = invoiceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Invoice not found"));
        return toResponse(invoice);
    }

    @Transactional(readOnly = true)
    public InvoiceResponse getInvoiceByNumber(String invoiceNumber) {
        Invoice invoice = invoiceRepository.findByInvoiceNumber(invoiceNumber)
                .orElseThrow(() -> new RuntimeException("Invoice not found"));
        return toResponse(invoice);
    }

    @Transactional(readOnly = true)
    public InvoiceResponse getInvoiceByToken(String token) {
        Invoice invoice = invoiceRepository.findByTrackingToken(token)
                .orElseThrow(() -> new RuntimeException("Invoice not found"));
        return toResponse(invoice);
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponse> getAllInvoices() {
        return invoiceRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponse> getInvoicesByCustomer(Long customerId) {
        return invoiceRepository.findByCustomerId(customerId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponse> getInvoicesByStatus(InvoiceStatus status) {
        return invoiceRepository.findByStatus(status).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public InvoiceResponse markAsViewed(String token) {
        Invoice invoice = invoiceRepository.findByTrackingToken(token)
                .orElseThrow(() -> new RuntimeException("Invoice not found"));

        if (invoice.getViewedAt() == null) {
            invoice.setViewedAt(LocalDateTime.now());
            if (invoice.getStatus() == InvoiceStatus.SENT) {
                invoice.setStatus(InvoiceStatus.VIEWED);
            }
            invoice = invoiceRepository.save(invoice);
        }

        return toResponse(invoice);
    }

    @Transactional
    public InvoiceResponse recordPayment(Long id, BigDecimal amount) {
        Invoice invoice = invoiceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Invoice not found"));

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("Payment amount must be greater than zero");
        }

        // Actualizar montos
        BigDecimal newPaidAmount = (invoice.getPaidAmount() != null ? invoice.getPaidAmount() : BigDecimal.ZERO)
                .add(amount);
        invoice.setPaidAmount(newPaidAmount);
        invoice.setRemainingAmount(invoice.getTotal().subtract(newPaidAmount));

        // Actualizar estado si está pagada
        if (invoice.getRemainingAmount().compareTo(BigDecimal.ZERO) <= 0) {
            invoice.setStatus(InvoiceStatus.PAID);
            invoice.setPaidAt(LocalDateTime.now());
        } else {
            invoice.setStatus(InvoiceStatus.PARTIALLY_PAID);
        }

        invoice = invoiceRepository.save(invoice);
        return toResponse(invoice);
    }

    @Transactional
    public InvoiceResponse cancelInvoice(Long id) {
        Invoice invoice = invoiceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Invoice not found"));

        if (invoice.getStatus() == InvoiceStatus.PAID) {
            throw new RuntimeException("Cannot cancel paid invoice");
        }

        invoice.setStatus(InvoiceStatus.CANCELLED);
        invoice = invoiceRepository.save(invoice);

        return toResponse(invoice);
    }

    @Transactional
    public InvoiceResponse duplicateInvoice(Long id) {
        Invoice original = invoiceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Invoice not found"));

        Invoice duplicate = Invoice.builder()
                .invoiceNumber(generateInvoiceNumber())
                .trackingToken(UUID.randomUUID().toString())
                .publicPaymentToken(UUID.randomUUID().toString())
                .paymentTokenExpiresAt(LocalDateTime.now().plusDays(90))
                .customer(original.getCustomer())
                .status(InvoiceStatus.DRAFT)
                .issueDate(LocalDate.now())
                .dueDate(original.getDueDate() != null ? original.getDueDate() : LocalDate.now().plusDays(15))
                .notes(original.getNotes())
                .terms(original.getTerms())
                .paidAmount(BigDecimal.ZERO)
                .sourceEstimate(original.getSourceEstimate())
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

        duplicate = invoiceRepository.save(duplicate);
        return toResponse(duplicate);
    }

    @Transactional
    public void checkAndUpdateOverdueInvoices() {
        List<Invoice> overdueInvoices = invoiceRepository
                .findOverdueInvoices(LocalDate.now());

        overdueInvoices.forEach(invoice -> {
            invoice.setStatus(InvoiceStatus.OVERDUE);
            invoiceRepository.save(invoice);
        });
    }

    @Transactional
    public void deleteInvoice(Long id) {
        Invoice invoice = invoiceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Invoice not found"));

        invoiceRepository.delete(invoice);
    }

    private String generateInvoiceNumber() {
        String prefix = "INV-" + LocalDate.now().getYear() + "-";
        String lastNumber = invoiceRepository.findLastInvoiceNumber(prefix);

        int nextNumber = 1;
        if (lastNumber != null) {
            String numberPart = lastNumber.substring(prefix.length());
            nextNumber = Integer.parseInt(numberPart) + 1;
        }

        return prefix + String.format("%04d", nextNumber);
    }

    // ==========================================
    // ✅ NUEVO MÉTODO: Aplicar Processing Fee
    // ==========================================
    /**
     * Aplica el processing fee (3%) al total de la factura
     * El cliente solo verá el total final sin desglose del 3%
     */
    private void applyProcessingFee(Invoice invoice) {
        // Verificar si está habilitado en la configuración
        if (!invoiceConfig.isIncludeProcessingFee()) {
            // ✅ IMPORTANTE: Asegurar que remainingAmount esté sincronizado incluso sin fee
            BigDecimal paid = invoice.getPaidAmount() != null ? invoice.getPaidAmount() : BigDecimal.ZERO;
            invoice.setRemainingAmount(invoice.getTotal().subtract(paid));
            return;
        }

        // Verificar que haya un total válido
        if (invoice.getTotal() == null || invoice.getTotal().compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }

        // Guardar el total original (antes del 3%)
        invoice.setSubtotalBeforeFee(invoice.getTotal());

        // Calcular el processing fee (3% del total)
        BigDecimal processingFee = invoice.getTotal()
                .multiply(invoiceConfig.getProcessingFeeRate())
                .setScale(2, RoundingMode.HALF_UP);

        // Sumar el 3% al total
        BigDecimal newTotal = invoice.getTotal().add(processingFee)
                .setScale(2, RoundingMode.HALF_UP);

        invoice.setTotal(newTotal);

        // Actualizar saldo pendiente
        BigDecimal paid = invoice.getPaidAmount() != null ? invoice.getPaidAmount() : BigDecimal.ZERO;
        invoice.setRemainingAmount(newTotal.subtract(paid));

        log.info("✅ Processing fee aplicado: {} -> Total final: {}", processingFee, newTotal);
    }

    public InvoiceResponse toResponse(Invoice invoice) {
        BigDecimal rate = BigDecimal.ONE;
        if (invoiceConfig.isIncludeProcessingFee()) {
            rate = BigDecimal.ONE.add(invoiceConfig.getProcessingFeeRate());
        }

        CustomerResponse customerResponse = CustomerResponse.builder()
                .id(invoice.getCustomer().getId())
                .nameCustomer(invoice.getCustomer().getNameCustomer())
                .emailCustomer(invoice.getCustomer().getEmailCustomer())
                .phone(invoice.getCustomer().getPhone())
                .companyName(invoice.getCustomer().getCompanyName())
                .build();

        List<LineItemResponse> lineItemResponses = new ArrayList<>();
        if (invoice.getLineItems() != null) {
            final BigDecimal finalRate = rate;
            lineItemResponses = invoice.getLineItems().stream()
                    .map(item -> LineItemResponse.builder()
                            .id(item.getId())
                            .description(item.getDescription())
                            .quantity(item.getQuantity())
                            .unitPrice((item.getUnitPrice() != null ? item.getUnitPrice() : BigDecimal.ZERO)
                                    .multiply(finalRate).setScale(2, RoundingMode.HALF_UP))
                            .discount(item.getDiscount() != null ? item.getDiscount() : BigDecimal.ZERO)
                            .taxRate(item.getTaxRate() != null ? item.getTaxRate() : BigDecimal.ZERO)
                            .subtotal((item.getSubtotal() != null ? item.getSubtotal() : BigDecimal.ZERO)
                                    .multiply(finalRate).setScale(2, RoundingMode.HALF_UP))
                            .total((item.getTotal() != null ? item.getTotal() : BigDecimal.ZERO).multiply(finalRate)
                                    .setScale(2, RoundingMode.HALF_UP))
                            .itemOrder(item.getItemOrder())
                            .build())
                    .collect(Collectors.toList());
        }

        return InvoiceResponse.builder()
                .id(invoice.getId())
                .invoiceNumber(invoice.getInvoiceNumber())
                .trackingToken(invoice.getTrackingToken())
                .customer(customerResponse)
                .sourceEstimateId(invoice.getSourceEstimate() != null ? invoice.getSourceEstimate().getId() : null)
                .status(invoice.getStatus().name())
                .issueDate(invoice.getIssueDate())
                .dueDate(invoice.getDueDate())
                .lineItems(lineItemResponses)
                .subtotal((invoice.getSubtotal() != null ? invoice.getSubtotal() : BigDecimal.ZERO).multiply(rate)
                        .setScale(2, RoundingMode.HALF_UP))
                .taxAmount((invoice.getTaxAmount() != null ? invoice.getTaxAmount() : BigDecimal.ZERO).multiply(rate)
                        .setScale(2, RoundingMode.HALF_UP))
                .discountAmount((invoice.getDiscountAmount() != null ? invoice.getDiscountAmount() : BigDecimal.ZERO)
                        .multiply(rate).setScale(2, RoundingMode.HALF_UP))
                .total(invoice.getTotal() != null ? invoice.getTotal() : BigDecimal.ZERO) // YA TIENE EL 3% APLICADO EN
                                                                                          // applyProcessingFee
                .paidAmount(invoice.getPaidAmount() != null ? invoice.getPaidAmount() : BigDecimal.ZERO)
                .remainingAmount(invoice.getRemainingAmount())
                .notes(invoice.getNotes())
                .terms(invoice.getTerms())
                .sentAt(invoice.getSentAt())
                .viewedAt(invoice.getViewedAt())
                .paidAt(invoice.getPaidAt())
                .createdAt(invoice.getCreatedAt())
                .updatedAt(invoice.getUpdatedAt())
                .build();
    }
}