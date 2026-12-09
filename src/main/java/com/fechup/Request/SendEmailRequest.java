package com.fechup.Request;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO para enviar correos de Estimates e Invoices
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SendEmailRequest {
    @Email(message = "Email must be valid")
    private String recipientEmail;

    @Size(max = 255, message = "Subject must not exceed 255 characters")
    private String subject;

    @Size(max = 2000, message = "Message must not exceed 2000 characters")
    private String message;
}
