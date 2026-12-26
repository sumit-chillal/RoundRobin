package com.roundrobin.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.roundrobin.dto.ErrorResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimitService rateLimitService;
    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        if (HttpMethod.POST.matches(request.getMethod())) {
            String path = request.getRequestURI();
            String clientKey = extractClientKey(request);

            if ("/api/v1/feedback".equals(path) && !rateLimitService.tryConsumeFeedback(clientKey)) {
                writeTooManyRequests(response, path, "Feedback submission rate limit exceeded. Please try again later.");
                return;
            }
            if (path.startsWith("/api/v1/vote/") && !rateLimitService.tryConsumeVote(clientKey)) {
                writeTooManyRequests(response, path, "Vote rate limit exceeded. Please try again later.");
                return;
            }
        }
        filterChain.doFilter(request, response);
    }

    private String extractClientKey(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr() == null ? "unknown" : request.getRemoteAddr();
    }

    private void writeTooManyRequests(HttpServletResponse response, String path, String message) throws IOException {
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        ErrorResponse body = new ErrorResponse(
                Instant.now(),
                HttpStatus.TOO_MANY_REQUESTS.value(),
                "Too Many Requests",
                message,
                path,
                Map.of()
        );
        objectMapper.writeValue(response.getOutputStream(), body);
    }
}
