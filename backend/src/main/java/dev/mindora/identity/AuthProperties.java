package dev.mindora.identity;

import jakarta.validation.constraints.NotBlank;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * @param password the single password that opens Mindora. Never committed: set it in
 * {@code backend/config/application.properties} locally and as {@code MINDORA_AUTH_PASSWORD} when
 * deployed. The application refuses to start without it.
 */
@Validated
@ConfigurationProperties("mindora.auth")
record AuthProperties(@NotBlank String password) {
}
