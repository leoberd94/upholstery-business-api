package com.fechup.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@ConfigurationProperties(prefix = "invoice")
@Data


public class InvoiceConfigProperties {

    /**
     * ¿Incluir automáticamente el processing fee?
     */
    private boolean includeProcessingFee = true;

    /**
     * Porcentaje del processing fee (0.03 = 3%)
     */
    private BigDecimal processingFeeRate = new BigDecimal("0.03");
}
