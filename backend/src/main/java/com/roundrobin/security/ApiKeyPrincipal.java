package com.roundrobin.security;

import java.util.UUID;

public record ApiKeyPrincipal(
        UUID keyId,
        UUID boardId,
        String boardSlug
) {
}
