package com.massagereservation.backend.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@RequiredArgsConstructor
public class CorsConfig {

    private final AppProperties appProperties;

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(appProperties.getSecurity().getCors().getAllowedOrigins());
        configuration.setAllowedMethods(appProperties.getSecurity().getCors().getAllowedMethods());
        configuration.setAllowedHeaders(appProperties.getSecurity().getCors().getAllowedHeaders());
        configuration.setExposedHeaders(appProperties.getSecurity().getCors().getExposedHeaders());
        configuration.setAllowCredentials(appProperties.getSecurity().getCors().isAllowCredentials());
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
