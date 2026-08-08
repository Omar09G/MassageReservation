package com.massagereservation.backend.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Data
@Validated
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    @NotBlank
    private String timezone = "America/Mexico_City";

    @NotNull
    private Security security = new Security();

    @NotNull
    private Cache cache = new Cache();

    @Data
    public static class Security {
        @NotNull
        private Cors cors = new Cors();
        @NotNull
        private Jwt jwt = new Jwt();
        @NotNull
        private RateLimit rateLimit = new RateLimit();
    }

    @Data
    public static class Cors {
        @NotEmpty
        private List<String> allowedOrigins = new ArrayList<>();
        @NotEmpty
        private List<String> allowedMethods = new ArrayList<>();
        @NotEmpty
        private List<String> allowedHeaders = new ArrayList<>();
        private List<String> exposedHeaders = new ArrayList<>();
        private boolean allowCredentials = true;
    }

    @Data
    public static class Jwt {
        @NotNull
        private Duration accessTokenExpiration = Duration.ofHours(24);
        @NotNull
        private Duration refreshTokenExpiration = Duration.ofDays(2);
        @NotBlank
        private String accessPublicKeyPath = "classpath:keys/jwt-public.pem";
        @NotBlank
        private String accessPrivateKeyPath = "classpath:keys/jwt-private.pem";
        @NotBlank
        private String refreshPublicKeyPath = "classpath:keys/refresh-public.pem";
        @NotBlank
        private String refreshPrivateKeyPath = "classpath:keys/refresh-private.pem";
        @NotBlank
        private String issuer = "massage-reservation";
        private boolean singleSessionPerUser = true;
        private boolean reuseActiveSession = false;
    }

    @Data
    public static class RateLimit {
        @NotNull
        private Policy login = new Policy(5, Duration.ofMinutes(15));
        @NotNull
        private Policy refresh = new Policy(10, Duration.ofMinutes(15));
        @NotNull
        private Policy register = new Policy(3, Duration.ofHours(1));
    }

    @Data
    public static class Policy {
        private int maxAttempts;
        @NotNull
        private Duration window;

        public Policy() {
            this.maxAttempts = 5;
            this.window = Duration.ofMinutes(15);
        }

        public Policy(int maxAttempts, Duration window) {
            this.maxAttempts = maxAttempts;
            this.window = window;
        }
    }

    @Data
    public static class Cache {
        @NotNull
        private Duration catalogsTtl = Duration.ofHours(12);
    }
}
