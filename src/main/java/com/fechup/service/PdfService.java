package com.fechup.service;

import com.fechup.modelos.Invoice;
import com.fechup.modelos.Estimate;
import com.fechup.modelos.LineItem;
import com.itextpdf.io.font.constants.StandardFonts;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.io.image.ImageData;
import com.itextpdf.layout.element.Image;

@Slf4j
@Service
public class PdfService {

        private static final DeviceRgb PRIMARY_COLOR = new DeviceRgb(238, 120, 107); // #EE786B
        private static final DeviceRgb DARK_BG = new DeviceRgb(26, 26, 26);
        private static final DeviceRgb LIGHT_GRAY = new DeviceRgb(240, 240, 240);

        private final NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(Locale.US);
        private final DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("MMM dd, yyyy");

        /**
         * Genera un PDF del invoice
         */
        public byte[] generateInvoicePdf(Invoice invoice) throws IOException {
                ByteArrayOutputStream baos = new ByteArrayOutputStream();

                try {
                        PdfWriter writer = new PdfWriter(baos);
                        PdfDocument pdfDoc = new PdfDocument(writer);
                        Document document = new Document(pdfDoc, PageSize.A4);
                        document.setMargins(40, 40, 40, 40);

                        // Fuentes
                        PdfFont boldFont = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
                        PdfFont regularFont = PdfFontFactory.createFont(StandardFonts.HELVETICA);

                        // 1. Header con logo y empresa
                        addHeader(document, boldFont, regularFont);

                        // 2. Información de Invoice y Cliente
                        addInvoiceInfo(document, invoice, boldFont, regularFont);

                        // 3. Tabla de Line Items
                        addLineItemsTable(document, invoice, boldFont, regularFont);

                        // 4. Totales
                        addTotalsSection(document, invoice, boldFont, regularFont);

                        // 5. Notas y términos
                        addNotesAndTerms(document, invoice, regularFont);

                        // 6. Footer
                        addFooter(document, regularFont);

                        document.close();

                        log.info("✅ PDF generado para invoice: {}", invoice.getInvoiceNumber());

                } catch (Exception e) {
                        log.error("❌ Error generando PDF: {}", e.getMessage());
                        throw new IOException("Error generating PDF: " + e.getMessage());
                }

                return baos.toByteArray();
        }

        /**
         * Genera un PDF del presupuesto (Estimate)
         */
        public byte[] generateEstimatePdf(Estimate estimate) throws IOException {
                ByteArrayOutputStream baos = new ByteArrayOutputStream();

                try {
                        PdfWriter writer = new PdfWriter(baos);
                        PdfDocument pdfDoc = new PdfDocument(writer);
                        Document document = new Document(pdfDoc, PageSize.A4);
                        document.setMargins(40, 40, 40, 40);

                        // Fuentes
                        PdfFont boldFont = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
                        PdfFont regularFont = PdfFontFactory.createFont(StandardFonts.HELVETICA);

                        // 1. Header con logo y empresa
                        addHeader(document, boldFont, regularFont);

                        // 2. Información de Estimate y Cliente
                        addEstimateInfo(document, estimate, boldFont, regularFont);

                        // 3. Tabla de Line Items
                        addLineItemsTableForEstimate(document, estimate, boldFont, regularFont);

                        // 4. Totales
                        addTotalsSectionForEstimate(document, estimate, boldFont, regularFont);

                        // 5. Notas y términos
                        addNotesAndTermsForEstimate(document, estimate, regularFont);

                        // 6. Footer
                        addFooter(document, regularFont);

                        document.close();

                        log.info("✅ PDF generado para estimate: {}", estimate.getEstimateNumber());

                } catch (Exception e) {
                        log.error("❌ Error generando PDF de estimate: {}", e.getMessage());
                        throw new IOException("Error generating Estimate PDF: " + e.getMessage());
                }

                return baos.toByteArray();
        }

        private void addHeader(Document document, PdfFont boldFont, PdfFont regularFont) {
                // Logo y nombre de empresa
                Table headerTable = new Table(UnitValue.createPercentArray(new float[] { 1, 1 }));
                headerTable.setWidth(UnitValue.createPercentValue(100));

                // Columna izquierda - Logo/Nombre
                Cell leftCell = new Cell().setBorder(Border.NO_BORDER);

                try {
                        ClassPathResource logoResource = new ClassPathResource("static/images/logo.png");
                        byte[] logoBytes = logoResource.getInputStream().readAllBytes();
                        ImageData imageData = ImageDataFactory.create(logoBytes);
                        Image logo = new Image(imageData).setHeight(50).setAutoScale(false).setMarginBottom(5);
                        leftCell.add(logo);
                } catch (Exception e) {
                        log.warn("⚠️ Logo no encontrado: {}", e.getMessage());
                        leftCell.add(new Paragraph("upholstery")
                                        .setFont(boldFont)
                                        .setFontSize(32)
                                        .setFontColor(ColorConstants.BLACK)
                                        .setMarginBottom(5));
                }

                leftCell.add(new Paragraph("Upholstery Co LLC")
                                .setFont(regularFont)
                                .setFontSize(10)
                                .setFontColor(ColorConstants.GRAY));

                // Columna derecha - Información de contacto
                Cell rightCell = new Cell()
                                .setBorder(Border.NO_BORDER)
                                .setTextAlignment(TextAlignment.RIGHT)
                                .add(new Paragraph("3517 Dora St")
                                                .setFont(regularFont)
                                                .setFontSize(9))
                                .add(new Paragraph("Fort Myers, FL 33916-5745")
                                                .setFont(regularFont)
                                                .setFontSize(9))
                                .add(new Paragraph("customerservice@example.com")
                                                .setFont(regularFont)
                                                .setFontSize(9)
                                                .setFontColor(PRIMARY_COLOR))
                                .add(new Paragraph("+1 (239) 271-9356")
                                                .setFont(regularFont)
                                                .setFontSize(9));

                headerTable.addCell(leftCell);
                headerTable.addCell(rightCell);

                document.add(headerTable);
                document.add(new Paragraph("\n"));
        }

        private void addInvoiceInfo(Document document, Invoice invoice, PdfFont boldFont, PdfFont regularFont) {
                // Título "INVOICE"
                document.add(new Paragraph("INVOICE")
                                .setFont(boldFont)
                                .setFontSize(24)
                                .setMarginBottom(20));

                // Info de Invoice y Cliente en dos columnas
                Table infoTable = new Table(UnitValue.createPercentArray(new float[] { 1, 1 }));
                infoTable.setWidth(UnitValue.createPercentValue(100));

                // Columna izquierda - Invoice details
                Cell leftInfo = new Cell()
                                .setBorder(Border.NO_BORDER)
                                .add(new Paragraph("Invoice Number")
                                                .setFont(boldFont)
                                                .setFontSize(10)
                                                .setMarginBottom(3))
                                .add(new Paragraph(invoice.getInvoiceNumber())
                                                .setFont(regularFont)
                                                .setFontSize(10)
                                                .setMarginBottom(10))
                                .add(new Paragraph("Issue Date")
                                                .setFont(boldFont)
                                                .setFontSize(10)
                                                .setMarginBottom(3))
                                .add(new Paragraph(invoice.getIssueDate().format(dateFormat))
                                                .setFont(regularFont)
                                                .setFontSize(10)
                                                .setMarginBottom(10))
                                .add(new Paragraph("Due Date")
                                                .setFont(boldFont)
                                                .setFontSize(10)
                                                .setMarginBottom(3))
                                .add(new Paragraph(invoice.getDueDate().format(dateFormat))
                                                .setFont(regularFont)
                                                .setFontSize(10));

                // Columna derecha - Customer details
                Cell rightInfo = new Cell()
                                .setBorder(Border.NO_BORDER)
                                .setTextAlignment(TextAlignment.RIGHT)
                                .add(new Paragraph("Bill To")
                                                .setFont(boldFont)
                                                .setFontSize(10)
                                                .setMarginBottom(3))
                                .add(new Paragraph(invoice.getCustomer().getNameCustomer())
                                                .setFont(regularFont)
                                                .setFontSize(10)
                                                .setMarginBottom(3));

                if (invoice.getCustomer().getCompanyName() != null) {
                        rightInfo.add(new Paragraph(invoice.getCustomer().getCompanyName())
                                        .setFont(regularFont)
                                        .setFontSize(9)
                                        .setMarginBottom(3));
                }

                if (invoice.getCustomer().getAddressLine1() != null) {
                        rightInfo.add(new Paragraph(invoice.getCustomer().getAddressLine1())
                                        .setFont(regularFont)
                                        .setFontSize(9)
                                        .setMarginBottom(3));
                }

                String cityStateZip = "";
                if (invoice.getCustomer().getCity() != null)
                        cityStateZip += invoice.getCustomer().getCity();
                if (invoice.getCustomer().getState() != null)
                        cityStateZip += ", " + invoice.getCustomer().getState();
                if (invoice.getCustomer().getZipCode() != null)
                        cityStateZip += " " + invoice.getCustomer().getZipCode();

                if (!cityStateZip.isEmpty()) {
                        rightInfo.add(new Paragraph(cityStateZip)
                                        .setFont(regularFont)
                                        .setFontSize(9)
                                        .setMarginBottom(3));
                }

                rightInfo.add(new Paragraph(invoice.getCustomer().getEmailCustomer())
                                .setFont(regularFont)
                                .setFontSize(9)
                                .setFontColor(PRIMARY_COLOR));

                infoTable.addCell(leftInfo);
                infoTable.addCell(rightInfo);

                document.add(infoTable);
                document.add(new Paragraph("\n"));
        }

        private void addEstimateInfo(Document document, Estimate estimate, PdfFont boldFont, PdfFont regularFont) {
                // Título "ESTIMATE"
                document.add(new Paragraph("ESTIMATE")
                                .setFont(boldFont)
                                .setFontSize(24)
                                .setMarginBottom(20));

                // Info de Estimate y Cliente en dos columnas
                Table infoTable = new Table(UnitValue.createPercentArray(new float[] { 1, 1 }));
                infoTable.setWidth(UnitValue.createPercentValue(100));

                // Columna izquierda - Estimate details
                Cell leftInfo = new Cell()
                                .setBorder(Border.NO_BORDER)
                                .add(new Paragraph("Estimate Number")
                                                .setFont(boldFont)
                                                .setFontSize(10)
                                                .setMarginBottom(3))
                                .add(new Paragraph(estimate.getEstimateNumber())
                                                .setFont(regularFont)
                                                .setFontSize(10)
                                                .setMarginBottom(10))
                                .add(new Paragraph("Issue Date")
                                                .setFont(boldFont)
                                                .setFontSize(10)
                                                .setMarginBottom(3))
                                .add(new Paragraph(estimate.getIssueDate().format(dateFormat))
                                                .setFont(regularFont)
                                                .setFontSize(10)
                                                .setMarginBottom(10))
                                .add(new Paragraph("Expiry Date")
                                                .setFont(boldFont)
                                                .setFontSize(10)
                                                .setMarginBottom(3))
                                .add(new Paragraph(estimate.getExpiryDate().format(dateFormat))
                                                .setFont(regularFont)
                                                .setFontSize(10));

                // Columna derecha - Customer details
                Cell rightInfo = new Cell()
                                .setBorder(Border.NO_BORDER)
                                .setTextAlignment(TextAlignment.RIGHT)
                                .add(new Paragraph("Estimate For")
                                                .setFont(boldFont)
                                                .setFontSize(10)
                                                .setMarginBottom(3))
                                .add(new Paragraph(estimate.getCustomer().getNameCustomer())
                                                .setFont(regularFont)
                                                .setFontSize(10)
                                                .setMarginBottom(3));

                if (estimate.getCustomer().getCompanyName() != null) {
                        rightInfo.add(new Paragraph(estimate.getCustomer().getCompanyName())
                                        .setFont(regularFont)
                                        .setFontSize(9)
                                        .setMarginBottom(3));
                }

                if (estimate.getCustomer().getAddressLine1() != null) {
                        rightInfo.add(new Paragraph(estimate.getCustomer().getAddressLine1())
                                        .setFont(regularFont)
                                        .setFontSize(9)
                                        .setMarginBottom(3));
                }

                String cityStateZip = "";
                if (estimate.getCustomer().getCity() != null)
                        cityStateZip += estimate.getCustomer().getCity();
                if (estimate.getCustomer().getState() != null)
                        cityStateZip += ", " + estimate.getCustomer().getState();
                if (estimate.getCustomer().getZipCode() != null)
                        cityStateZip += " " + estimate.getCustomer().getZipCode();

                if (!cityStateZip.isEmpty()) {
                        rightInfo.add(new Paragraph(cityStateZip)
                                        .setFont(regularFont)
                                        .setFontSize(9)
                                        .setMarginBottom(3));
                }

                rightInfo.add(new Paragraph(estimate.getCustomer().getEmailCustomer())
                                .setFont(regularFont)
                                .setFontSize(9)
                                .setFontColor(PRIMARY_COLOR));

                infoTable.addCell(leftInfo);
                infoTable.addCell(rightInfo);

                document.add(infoTable);
                document.add(new Paragraph("\n"));
        }

        private void addLineItemsTable(Document document, Invoice invoice, PdfFont boldFont, PdfFont regularFont) {
                // Tabla de items
                float[] columnWidths = { 4, 1, 1.5f, 1.5f };
                Table table = new Table(UnitValue.createPercentArray(columnWidths));
                table.setWidth(UnitValue.createPercentValue(100));

                // Header
                table.addHeaderCell(createHeaderCell("Description", boldFont));
                table.addHeaderCell(createHeaderCell("Qty", boldFont).setTextAlignment(TextAlignment.CENTER));
                table.addHeaderCell(createHeaderCell("Rate", boldFont).setTextAlignment(TextAlignment.RIGHT));
                table.addHeaderCell(createHeaderCell("Amount", boldFont).setTextAlignment(TextAlignment.RIGHT));

                // Items
                for (LineItem item : invoice.getLineItems()) {
                        table.addCell(createItemCell(item.getDescription(), regularFont));
                        table.addCell(createItemCell(item.getQuantity().toString(), regularFont)
                                        .setTextAlignment(TextAlignment.CENTER));
                        table.addCell(createItemCell(formatCurrency(item.getUnitPrice()), regularFont)
                                        .setTextAlignment(TextAlignment.RIGHT));
                        table.addCell(createItemCell(formatCurrency(item.getTotal()), regularFont)
                                        .setTextAlignment(TextAlignment.RIGHT));
                }

                document.add(table);
                document.add(new Paragraph("\n"));
        }

        private void addLineItemsTableForEstimate(Document document, Estimate estimate, PdfFont boldFont,
                        PdfFont regularFont) {
                // Tabla de items
                float[] columnWidths = { 4, 1, 1.5f, 1.5f };
                Table table = new Table(UnitValue.createPercentArray(columnWidths));
                table.setWidth(UnitValue.createPercentValue(100));

                // Header
                table.addHeaderCell(createHeaderCell("Description", boldFont));
                table.addHeaderCell(createHeaderCell("Qty", boldFont).setTextAlignment(TextAlignment.CENTER));
                table.addHeaderCell(createHeaderCell("Rate", boldFont).setTextAlignment(TextAlignment.RIGHT));
                table.addHeaderCell(createHeaderCell("Amount", boldFont).setTextAlignment(TextAlignment.RIGHT));

                // Items
                for (LineItem item : estimate.getLineItems()) {
                        table.addCell(createItemCell(item.getDescription(), regularFont));
                        table.addCell(createItemCell(item.getQuantity().toString(), regularFont)
                                        .setTextAlignment(TextAlignment.CENTER));
                        table.addCell(createItemCell(formatCurrency(item.getUnitPrice()), regularFont)
                                        .setTextAlignment(TextAlignment.RIGHT));
                        table.addCell(createItemCell(formatCurrency(item.getTotal()), regularFont)
                                        .setTextAlignment(TextAlignment.RIGHT));
                }

                document.add(table);
                document.add(new Paragraph("\n"));
        }

        private void addTotalsSection(Document document, Invoice invoice, PdfFont boldFont, PdfFont regularFont) {
                // Tabla de totales (alineada a la derecha)
                Table totalsTable = new Table(UnitValue.createPercentArray(new float[] { 3, 2 }));
                totalsTable.setWidth(UnitValue.createPercentValue(50));
                totalsTable.setHorizontalAlignment(com.itextpdf.layout.properties.HorizontalAlignment.RIGHT);

                // Subtotal
                totalsTable.addCell(createTotalLabelCell("Subtotal", regularFont));
                totalsTable.addCell(createTotalValueCell(formatCurrency(invoice.getSubtotal()), regularFont));

                // Discount (si existe)
                if (invoice.getDiscountAmount() != null && invoice.getDiscountAmount().compareTo(BigDecimal.ZERO) > 0) {
                        totalsTable.addCell(createTotalLabelCell("Discount", regularFont));
                        totalsTable.addCell(createTotalValueCell("-" + formatCurrency(invoice.getDiscountAmount()),
                                        regularFont));
                }

                // Tax (si existe)
                if (invoice.getTaxAmount() != null && invoice.getTaxAmount().compareTo(BigDecimal.ZERO) > 0) {
                        totalsTable.addCell(createTotalLabelCell("Tax", regularFont));
                        totalsTable.addCell(createTotalValueCell(formatCurrency(invoice.getTaxAmount()), regularFont));
                }

                // Total
                totalsTable.addCell(createTotalLabelCell("Total", boldFont)
                                .setBackgroundColor(LIGHT_GRAY));
                totalsTable.addCell(createTotalValueCell(formatCurrency(invoice.getTotal()), boldFont)
                                .setBackgroundColor(LIGHT_GRAY));

                // Amount Paid (si existe)
                if (invoice.getPaidAmount() != null && invoice.getPaidAmount().compareTo(BigDecimal.ZERO) > 0) {
                        totalsTable.addCell(createTotalLabelCell("Amount Paid", regularFont));
                        totalsTable.addCell(createTotalValueCell(formatCurrency(invoice.getPaidAmount()), regularFont)
                                        .setFontColor(ColorConstants.GREEN));
                }

                // Balance Due
                totalsTable.addCell(createTotalLabelCell("Balance Due", boldFont)
                                .setFontColor(PRIMARY_COLOR));
                totalsTable.addCell(createTotalValueCell(formatCurrency(invoice.getRemainingAmount()), boldFont)
                                .setFontColor(PRIMARY_COLOR)
                                .setFontSize(14));

                document.add(totalsTable);
                document.add(new Paragraph("\n"));
        }

        private void addTotalsSectionForEstimate(Document document, Estimate estimate, PdfFont boldFont,
                        PdfFont regularFont) {
                // Tabla de totales (alineada a la derecha)
                Table totalsTable = new Table(UnitValue.createPercentArray(new float[] { 3, 2 }));
                totalsTable.setWidth(UnitValue.createPercentValue(50));
                totalsTable.setHorizontalAlignment(com.itextpdf.layout.properties.HorizontalAlignment.RIGHT);

                // Subtotal
                totalsTable.addCell(createTotalLabelCell("Subtotal", regularFont));
                totalsTable.addCell(createTotalValueCell(formatCurrency(estimate.getSubtotal()), regularFont));

                // Discount (si existe)
                if (estimate.getDiscountAmount() != null
                                && estimate.getDiscountAmount().compareTo(BigDecimal.ZERO) > 0) {
                        totalsTable.addCell(createTotalLabelCell("Discount", regularFont));
                        totalsTable.addCell(createTotalValueCell("-" + formatCurrency(estimate.getDiscountAmount()),
                                        regularFont));
                }

                // Tax (si existe)
                if (estimate.getTaxAmount() != null && estimate.getTaxAmount().compareTo(BigDecimal.ZERO) > 0) {
                        totalsTable.addCell(createTotalLabelCell("Tax", regularFont));
                        totalsTable.addCell(createTotalValueCell(formatCurrency(estimate.getTaxAmount()), regularFont));
                }

                // Total
                totalsTable.addCell(createTotalLabelCell("Total", boldFont)
                                .setBackgroundColor(LIGHT_GRAY));
                totalsTable.addCell(createTotalValueCell(formatCurrency(estimate.getTotal()), boldFont)
                                .setBackgroundColor(LIGHT_GRAY));

                document.add(totalsTable);
                document.add(new Paragraph("\n"));
        }

        private void addNotesAndTermsForEstimate(Document document, Estimate estimate, PdfFont regularFont) {
                if (estimate.getNotes() != null && !estimate.getNotes().isEmpty()) {
                        document.add(new Paragraph("Notes")
                                        .setFont(regularFont)
                                        .setFontSize(10)
                                        .setBold()
                                        .setMarginBottom(5));
                        document.add(new Paragraph(estimate.getNotes())
                                        .setFont(regularFont)
                                        .setFontSize(9)
                                        .setMarginBottom(15));
                }

                if (estimate.getTerms() != null && !estimate.getTerms().isEmpty()) {
                        document.add(new Paragraph("Terms & Conditions")
                                        .setFont(regularFont)
                                        .setFontSize(10)
                                        .setBold()
                                        .setMarginBottom(5));
                        document.add(new Paragraph(estimate.getTerms())
                                        .setFont(regularFont)
                                        .setFontSize(9));
                }
        }

        private void addNotesAndTerms(Document document, Invoice invoice, PdfFont regularFont) {
                if (invoice.getNotes() != null && !invoice.getNotes().isEmpty()) {
                        document.add(new Paragraph("Notes")
                                        .setFont(regularFont)
                                        .setFontSize(10)
                                        .setBold()
                                        .setMarginBottom(5));
                        document.add(new Paragraph(invoice.getNotes())
                                        .setFont(regularFont)
                                        .setFontSize(9)
                                        .setMarginBottom(15));
                }

                if (invoice.getTerms() != null && !invoice.getTerms().isEmpty()) {
                        document.add(new Paragraph("Terms & Conditions")
                                        .setFont(regularFont)
                                        .setFontSize(10)
                                        .setBold()
                                        .setMarginBottom(5));
                        document.add(new Paragraph(invoice.getTerms())
                                        .setFont(regularFont)
                                        .setFontSize(9));
                }
        }

        private void addFooter(Document document, PdfFont regularFont) {
                document.add(new Paragraph("\n\n"));
                document.add(new Paragraph("Thank you for your business!")
                                .setFont(regularFont)
                                .setFontSize(10)
                                .setTextAlignment(TextAlignment.CENTER)
                                .setFontColor(ColorConstants.GRAY));
        }

        // Helper methods
        private Cell createHeaderCell(String text, PdfFont font) {
                return new Cell()
                                .add(new Paragraph(text).setFont(font).setFontSize(10))
                                .setBackgroundColor(DARK_BG)
                                .setFontColor(ColorConstants.WHITE)
                                .setPadding(8)
                                .setBorder(Border.NO_BORDER);
        }

        private Cell createItemCell(String text, PdfFont font) {
                return new Cell()
                                .add(new Paragraph(text).setFont(font).setFontSize(9))
                                .setPadding(8)
                                .setBorder(Border.NO_BORDER)
                                .setBorderBottom(new com.itextpdf.layout.borders.SolidBorder(LIGHT_GRAY, 1));
        }

        private Cell createTotalLabelCell(String text, PdfFont font) {
                return new Cell()
                                .add(new Paragraph(text).setFont(font).setFontSize(10))
                                .setPadding(5)
                                .setBorder(Border.NO_BORDER)
                                .setTextAlignment(TextAlignment.RIGHT);
        }

        private Cell createTotalValueCell(String text, PdfFont font) {
                return new Cell()
                                .add(new Paragraph(text).setFont(font).setFontSize(10))
                                .setPadding(5)
                                .setBorder(Border.NO_BORDER)
                                .setTextAlignment(TextAlignment.RIGHT);
        }

        private String formatCurrency(BigDecimal amount) {
                return currencyFormat.format(amount != null ? amount : BigDecimal.ZERO);
        }
}
