package com.fechup.config;

import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.JsonFactory;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.calendar.Calendar;
import com.google.api.services.calendar.CalendarScopes;
import com.google.auth.http.HttpCredentialsAdapter;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.auth.oauth2.ServiceAccountCredentials;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

import java.io.IOException;
import java.io.InputStream;
import java.security.GeneralSecurityException;
import java.util.Collections;

@Slf4j
@Configuration
@ConditionalOnProperty(name = "google.calendar.enabled", havingValue = "true")
public class GoogleCalendarConfig {

    private static final String APPLICATION_NAME = "Upholstery Calendar Service";
    private static final JsonFactory JSON_FACTORY = GsonFactory.getDefaultInstance();

    @Value("${google.calendar.id:primary}")
    private String calendarId;

    @Value("${google.calendar.user:customerservice@example.com}")
    private String calendarUser;

    @Value("${google.calendar.credentials:classpath:credentials.json}")
    private Resource credentialsResource;

    @Bean
    public Calendar googleCalendar() {
        try {
            log.info("🔄 Inicializando Google Calendar con Domain-Wide Delegation...");
            log.info("📧 Usuario delegado: {}", calendarUser);

            final NetHttpTransport HTTP_TRANSPORT = GoogleNetHttpTransport.newTrustedTransport();

            // Cargar credenciales desde el archivo JSON
            GoogleCredentials credentials;
            try (InputStream in = credentialsResource.getInputStream()) {
                credentials = ServiceAccountCredentials.fromStream(in)
                        .createScoped(Collections.singletonList(CalendarScopes.CALENDAR))
                        .createDelegated(calendarUser);
            }

            log.info("✅ Credenciales con delegación configuradas");

            Calendar calendar = new Calendar.Builder(
                    HTTP_TRANSPORT,
                    JSON_FACTORY,
                    new HttpCredentialsAdapter(credentials))
                    .setApplicationName(APPLICATION_NAME)
                    .build();

            log.info("✅ Google Calendar Service inicializado correctamente");
            log.info("📅 Calendar ID configurado: {}", calendarId);

            return calendar;

        } catch (GeneralSecurityException e) {
            log.error("❌ Error de seguridad al inicializar Google Calendar: {}", e.getMessage());
            log.warn("⚠️ La aplicación continuará SIN Google Calendar");
            return null;
        } catch (IOException e) {
            log.error("❌ Error de I/O al inicializar Google Calendar: {}", e.getMessage());
            log.error("💡 Verifica que el archivo credentials.json esté en src/main/resources/");
            log.warn("⚠️ La aplicación continuará SIN Google Calendar");
            return null;
        } catch (Exception e) {
            log.error("❌ Error inesperado: {}", e.getMessage(), e);
            return null;
        }
    }
}