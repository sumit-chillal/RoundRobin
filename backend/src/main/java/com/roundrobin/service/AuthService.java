package com.roundrobin.service;

import com.roundrobin.domain.Board;
import com.roundrobin.domain.BoardMember;
import com.roundrobin.domain.BoardMemberRole;
import com.roundrobin.domain.User;
import com.roundrobin.domain.UserRole;
import com.roundrobin.dto.AuthLoginRequest;
import com.roundrobin.dto.AuthMeResponse;
import com.roundrobin.dto.AuthRegisterRequest;
import com.roundrobin.dto.AuthResponse;
import com.roundrobin.dto.BoardAccessResponse;
import com.roundrobin.exception.ConflictException;
import com.roundrobin.exception.ResourceNotFoundException;
import com.roundrobin.repository.BoardMemberRepository;
import com.roundrobin.repository.BoardRepository;
import com.roundrobin.repository.UserRepository;
import com.roundrobin.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final BoardRepository boardRepository;
    private final BoardMemberRepository boardMemberRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public AuthResponse register(AuthRegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists");
        }

        User user = User.builder()
                .email(normalizedEmail)
                .name(request.name().trim())
                .passwordHash(passwordEncoder.encode(request.password()))
                .role(UserRole.USER)
                .build();

        User saved = userRepository.save(user);
        String token = jwtService.generateToken(saved);
        return new AuthResponse(token, "Bearer", jwtService.getExpirationSeconds(), DtoMapper.toUserSummary(saved));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(AuthLoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid email or password");
        }

        String token = jwtService.generateToken(user);
        return new AuthResponse(token, "Bearer", jwtService.getExpirationSeconds(), DtoMapper.toUserSummary(user));
    }

    @Transactional(readOnly = true)
    public AuthMeResponse getCurrentUserProfile(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Map<UUID, BoardAccessResponse> accessible = new LinkedHashMap<>();
        List<BoardMember> memberships = boardMemberRepository.findWithBoardByUserId(userId);
        for (BoardMember membership : memberships) {
            Board b = membership.getBoard();
            accessible.put(b.getId(), new BoardAccessResponse(b.getId(), b.getName(), b.getSlug(), membership.getRole()));
        }

        if (user.getRole() == UserRole.ADMIN) {
            for (Board b : boardRepository.findAll(Sort.by(Sort.Order.asc("name")))) {
                accessible.putIfAbsent(b.getId(), new BoardAccessResponse(b.getId(), b.getName(), b.getSlug(), BoardMemberRole.ADMIN));
            }
        }

        return new AuthMeResponse(DtoMapper.toUserSummary(user), List.copyOf(accessible.values()));
    }
}
