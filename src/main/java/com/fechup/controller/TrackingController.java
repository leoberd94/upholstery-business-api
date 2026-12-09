package com.fechup.controller;

import com.fechup.modelos.DocumentTypeEnum;
import com.fechup.response.EmailTrackingResponse;
import com.fechup.service.EmailService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tracking")
@RequiredArgsConstructor
public class TrackingController {

    private final EmailService emailService;

    @GetMapping("/pixel/{token}")
    public ResponseEntity<byte[]> trackOpen(@PathVariable String token,
                                            HttpServletRequest request) {
        String userAgent = request.getHeader("User-Agent");
        String ipAddress = request.getRemoteAddr();

        emailService.trackEmailOpen(token, userAgent, ipAddress);

        // Return 1x1 transparent pixel
        byte[] pixel = new byte[]{
                (byte) 0x47, (byte) 0x49, (byte) 0x46, (byte) 0x38, (byte) 0x39, (byte) 0x61,
                (byte) 0x01, (byte) 0x00, (byte) 0x01, (byte) 0x00, (byte) 0x80, (byte) 0x00,
                (byte) 0x00, (byte) 0xFF, (byte) 0xFF, (byte) 0xFF, (byte) 0x00, (byte) 0x00,
                (byte) 0x00, (byte) 0x21, (byte) 0xF9, (byte) 0x04, (byte) 0x01, (byte) 0x00,
                (byte) 0x00, (byte) 0x00, (byte) 0x00, (byte) 0x2C, (byte) 0x00, (byte) 0x00,
                (byte) 0x00, (byte) 0x00, (byte) 0x01, (byte) 0x00, (byte) 0x01, (byte) 0x00,
                (byte) 0x00, (byte) 0x02, (byte) 0x02, (byte) 0x44, (byte) 0x01, (byte) 0x00,
                (byte) 0x3B
        };

        return ResponseEntity.ok()
                .header("Content-Type", "image/gif")
                .header("Cache-Control", "no-cache, no-store, must-revalidate")
                .body(pixel);
    }
    @GetMapping("/click/{token}")
    public ResponseEntity<Void> trackClick(
            @PathVariable String token,
            @RequestParam(required = false) String url,  // ← URL del link clickeado
            HttpServletRequest request) {

        String userAgent = request.getHeader("User-Agent");
        String ipAddress = request.getRemoteAddr();
        String clickedUrl = url != null ? url : "unknown";

        emailService.trackEmailClick(token, clickedUrl, userAgent, ipAddress);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/document/{type}/{id}")
    public ResponseEntity<List<EmailTrackingResponse>> getDocumentTracking(
            @PathVariable DocumentTypeEnum type, @PathVariable Long id) {
        return ResponseEntity.ok(emailService.getTrackingByDocument(type, id));
    }
}
