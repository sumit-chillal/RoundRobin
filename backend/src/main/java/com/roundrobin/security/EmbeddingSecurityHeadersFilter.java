package com.roundrobin.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class EmbeddingSecurityHeadersFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String path = request.getRequestURI();

        if (isProtectedAdminPath(path)) {
            response.setHeader("Content-Security-Policy", "frame-ancestors 'none'");
            response.setHeader("X-Frame-Options", "DENY");
        } else if (isEmbeddableOrPublicPath(path)) {
            response.setHeader("Content-Security-Policy", "frame-ancestors *");
            // Ensure no conflicting X-Frame-Options blocks iframe embedding
            response.setHeader("X-Frame-Options", "");
        } else {
            response.setHeader("Content-Security-Policy", "frame-ancestors 'self'");
            response.setHeader("X-Frame-Options", "SAMEORIGIN");
        }

        filterChain.doFilter(request, response);
    }

    private boolean isProtectedAdminPath(String path) {
        return path.startsWith("/admin") || path.startsWith("/api/v1/admin");
    }

    private boolean isEmbeddableOrPublicPath(String path) {
        return path.startsWith("/embed")
                || path.startsWith("/api/v1/public/")
                || path.startsWith("/api/v1/board/")
                || path.equals("/api/v1/feedback")
                || path.startsWith("/api/v1/feedback/")
                || path.startsWith("/api/v1/vote/")
                || path.equals("/api/v1/roadmap")
                || path.equals("/api/v1/announcements");
    }
}
