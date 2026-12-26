package com.roundrobin.controller;

import com.roundrobin.dto.DomainVerificationResponse;
import com.roundrobin.service.BoardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/internal")
@RequiredArgsConstructor
@Tag(name = "Internal", description = "Internal infrastructure endpoints (e.g., Caddy on-demand TLS verification)")
public class InternalDomainController {

    private final BoardService boardService;

    @GetMapping("/verify-domain")
    @Operation(summary = "Verify whether a custom domain is registered on a board (200 or 404)")
    public ResponseEntity<DomainVerificationResponse> verifyDomain(@RequestParam String domain) {
        String normalized = boardService.normalizeHost(domain);
        boolean verified = normalized != null && boardService.isDomainRegistered(normalized);
        if (!verified) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(new DomainVerificationResponse(normalized, true));
    }
}
