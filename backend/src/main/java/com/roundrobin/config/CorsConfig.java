package com.roundrobin.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
public class CorsConfig {

    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${app.security.cors.allowed-origins}") String allowedOrigins
    ) {
        List<String> origins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();

        CorsConfiguration dashboardConfig = new CorsConfiguration();
        dashboardConfig.setAllowedOrigins(origins);
        dashboardConfig.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        dashboardConfig.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-API-Key", "X-Voter-Fingerprint"));
        dashboardConfig.setAllowCredentials(true);

        CorsConfiguration publicWidgetConfig = new CorsConfiguration();
        publicWidgetConfig.setAllowedOriginPatterns(List.of("*"));
        publicWidgetConfig.setAllowedMethods(List.of("GET", "POST", "OPTIONS"));
        publicWidgetConfig.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-API-Key", "X-Voter-Fingerprint"));
        publicWidgetConfig.setAllowCredentials(false);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/v1/public/**", publicWidgetConfig);
        source.registerCorsConfiguration("/api/v1/board/**", publicWidgetConfig);
        source.registerCorsConfiguration("/api/v1/feedback", publicWidgetConfig);
        source.registerCorsConfiguration("/api/v1/feedback/*/comments", publicWidgetConfig);
        source.registerCorsConfiguration("/api/v1/vote/*", publicWidgetConfig);
        source.registerCorsConfiguration("/api/v1/roadmap", publicWidgetConfig);
        source.registerCorsConfiguration("/api/v1/announcements", publicWidgetConfig);
        source.registerCorsConfiguration("/api/v1/**", dashboardConfig);
        return source;
    }
}
