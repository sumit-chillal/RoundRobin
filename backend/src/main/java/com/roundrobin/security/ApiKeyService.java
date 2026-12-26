package com.roundrobin.security;

import com.roundrobin.domain.ApiKey;
import com.roundrobin.domain.Board;
import com.roundrobin.dto.ApiKeyCreatedResponse;
import com.roundrobin.exception.ResourceNotFoundException;
import com.roundrobin.repository.ApiKeyRepository;
import com.roundrobin.repository.BoardRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ApiKeyService {

    private static final String KEY_PREFIX_TAG = "rr_live_";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final ApiKeyRepository apiKeyRepository;
    private final BoardRepository boardRepository;

    @Transactional
    public ApiKeyCreatedResponse createKey(UUID boardId, String name) {
        Board board = boardRepository.findById(boardId)
                .orElseThrow(() -> new ResourceNotFoundException("Board not found: " + boardId));

        byte[] randomBytes = new byte[24];
        SECURE_RANDOM.nextBytes(randomBytes);
        String rawKey = KEY_PREFIX_TAG + HexFormat.of().formatHex(randomBytes);
        String prefix = rawKey.substring(0, KEY_PREFIX_TAG.length() + 6);
        String hash = sha256Hex(rawKey);

        ApiKey saved = apiKeyRepository.save(ApiKey.builder()
                .board(board)
                .name(name.trim())
                .keyPrefix(prefix)
                .keyHash(hash)
                .active(true)
                .build());

        return new ApiKeyCreatedResponse(
                saved.getId(),
                board.getId(),
                saved.getName(),
                saved.getKeyPrefix(),
                rawKey,
                saved.isActive(),
                saved.getCreatedAt()
        );
    }

    @Transactional
    public void revokeKey(UUID keyId) {
        ApiKey apiKey = apiKeyRepository.findById(keyId)
                .orElseThrow(() -> new ResourceNotFoundException("API key not found: " + keyId));
        apiKey.setActive(false);
        apiKeyRepository.save(apiKey);
    }

    @Transactional
    public Optional<ApiKeyPrincipal> authenticateAndTouch(String rawKey) {
        if (rawKey == null || rawKey.isBlank()) {
            return Optional.empty();
        }
        String hash = sha256Hex(rawKey.trim());
        Optional<ApiKey> match = apiKeyRepository.findActiveWithBoardByKeyHash(hash);
        if (match.isEmpty()) {
            return Optional.empty();
        }
        ApiKey entity = match.get();
        entity.setLastUsedAt(Instant.now());
        apiKeyRepository.save(entity);
        return Optional.of(new ApiKeyPrincipal(
                entity.getId(),
                entity.getBoard().getId(),
                entity.getBoard().getSlug()
        ));
    }

    public String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encoded = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(encoded);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm not available", ex);
        }
    }
}
