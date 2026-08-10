package com.app.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
public class CorsConfig {

    /**
     * Configure Cross-Origin Resource Sharing (CORS) for the application.
     * This bean controls which frontend origins can access the backend,
     * which headers may be sent, and which methods are allowed.
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();

        // Allow credentials such as cookies or authorization headers.
        config.setAllowCredentials(true);

        // Allowed frontend origins. Add or remove origins as needed.
        config.setAllowedOriginPatterns(List.of(
                "http://localhost:5173",
                "http://localhost:5174",
                "http://localhost:8080",
                "http://127.0.0.1:5500",
                "http://10.53.251.95:5173",
                "http://10.53.251.95:8081"

        ));
        config.setAllowedHeaders(Arrays.asList(
                "Origin", "Content-Type", "Accept", "Authorization",
                "X-Requested-With", "X-Auth-Token", "X-Requested-With"
        ));
        config.setExposedHeaders(Arrays.asList(
                "Authorization", "Content-Type", "X-Auth-Token"
        ));
        config.setAllowedMethods(Arrays.asList(
                "GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"
        ));

        // How long the browser can cache the preflight response before sending another OPTIONS request.
        config.setMaxAge(3600L); // 1 hour

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}