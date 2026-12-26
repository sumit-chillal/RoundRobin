package com.roundrobin.security;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final ApiKeyAuthenticationFilter apiKeyAuthenticationFilter;
    private final RateLimitFilter rateLimitFilter;
    private final EmbeddingSecurityHeadersFilter embeddingSecurityHeadersFilter;
    private final RestAuthenticationEntryPoint authenticationEntryPoint;
    private final RestAccessDeniedHandler accessDeniedHandler;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .headers(headers -> headers.frameOptions(frame -> frame.disable()))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler)
                )
                .authorizeHttpRequests(auth -> auth
                        // OpenAPI / Swagger UI, static uploads & Embed routes
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/embed/**", "/uploads/**").permitAll()
                        // Public Auth endpoints
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/login").permitAll()
                        // Public Team Invite lookup & accept
                        .requestMatchers(HttpMethod.GET, "/api/v1/team/invite/*").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/team/invite/accept").permitAll()
                        // Public Board, Roadmap, Changelog reads
                        .requestMatchers(HttpMethod.GET, "/api/v1/board/resolve").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/board/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/internal/verify-domain").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/roadmap").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/announcements").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/feedback/*").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/feedback/*/comments").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/feedback/*/sub-issues").permitAll()
                        // Feedback, Vote, Comment, Sub-issue & Image Upload writes
                        .requestMatchers(HttpMethod.POST, "/api/v1/feedback").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/feedback/*/sub-issues").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/vote/*").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/feedback/*/comments").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/uploads/images").permitAll()
                        // Admin moderation, analytics, API keys, settings, and team management
                        .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/v1/team/**").hasRole("ADMIN")
                        // Public API namespace requires valid X-API-Key
                        .requestMatchers("/api/v1/public/**").hasRole("API_KEY")
                        // Board & Announcement writes require authenticated JWT
                        .requestMatchers(HttpMethod.POST, "/api/v1/boards").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/v1/announcement").hasRole("ADMIN")
                        .anyRequest().authenticated()
                )
                .addFilterBefore(embeddingSecurityHeadersFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(apiKeyAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(rateLimitFilter, ApiKeyAuthenticationFilter.class)
                .build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
