package com.roundrobin.service;

import com.roundrobin.domain.Board;
import com.roundrobin.domain.BoardMember;
import com.roundrobin.domain.TeamInvite;
import com.roundrobin.domain.TeamInviteStatus;
import com.roundrobin.domain.User;
import com.roundrobin.domain.UserRole;
import com.roundrobin.dto.AcceptTeamInviteRequest;
import com.roundrobin.dto.AuthResponse;
import com.roundrobin.dto.BoardMemberResponse;
import com.roundrobin.dto.CreateTeamInviteRequest;
import com.roundrobin.dto.TeamInviteInfoResponse;
import com.roundrobin.dto.TeamInviteResponse;
import com.roundrobin.event.TeamInviteCreatedEvent;
import com.roundrobin.exception.ConflictException;
import com.roundrobin.exception.ResourceNotFoundException;
import com.roundrobin.repository.BoardMemberRepository;
import com.roundrobin.repository.BoardRepository;
import com.roundrobin.repository.TeamInviteRepository;
import com.roundrobin.repository.UserRepository;
import com.roundrobin.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TeamService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final long INVITE_EXPIRY_DAYS = 7;

    private final BoardService boardService;
    private final BoardRepository boardRepository;
    private final TeamInviteRepository teamInviteRepository;
    private final BoardMemberRepository boardMemberRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public TeamInviteResponse createInvite(CreateTeamInviteRequest request) {
        Board board = boardService.resolveBoard(request.boardId(), request.boardSlug());
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String token = generateSecureToken();
        Instant expiresAt = Instant.now().plus(INVITE_EXPIRY_DAYS, ChronoUnit.DAYS);

        TeamInvite saved = teamInviteRepository.save(TeamInvite.builder()
                .board(board)
                .email(email)
                .role(request.role())
                .token(token)
                .status(TeamInviteStatus.PENDING)
                .expiresAt(expiresAt)
                .build());

        eventPublisher.publishEvent(new TeamInviteCreatedEvent(
                saved.getId(),
                board.getId(),
                board.getName(),
                board.getSlug(),
                saved.getEmail(),
                saved.getRole(),
                saved.getToken(),
                saved.getExpiresAt(),
                board.getDefaultLanguage()
        ));

        return new TeamInviteResponse(
                saved.getId(),
                board.getId(),
                board.getName(),
                board.getSlug(),
                saved.getEmail(),
                saved.getRole(),
                saved.getToken(),
                saved.getStatus(),
                saved.getExpiresAt(),
                saved.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public TeamInviteInfoResponse getInviteByToken(String token) {
        TeamInvite invite = teamInviteRepository.findWithBoardByToken(token.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Invite not found"));
        boolean valid = invite.getStatus() == TeamInviteStatus.PENDING
                && invite.getExpiresAt().isAfter(Instant.now());
        return new TeamInviteInfoResponse(
                invite.getEmail(),
                invite.getBoard().getId(),
                invite.getBoard().getName(),
                invite.getBoard().getSlug(),
                invite.getRole(),
                invite.getStatus(),
                valid,
                invite.getExpiresAt()
        );
    }

    @Transactional
    public AuthResponse acceptInvite(AcceptTeamInviteRequest request) {
        TeamInvite invite = teamInviteRepository.findWithBoardByToken(request.token().trim())
                .orElseThrow(() -> new ResourceNotFoundException("Invite not found"));

        if (invite.getStatus() != TeamInviteStatus.PENDING) {
            throw new ConflictException("Invite is no longer pending (status: " + invite.getStatus() + ")");
        }
        if (!invite.getExpiresAt().isAfter(Instant.now())) {
            throw new ConflictException("Invite has expired");
        }

        Optional<User> existingUser = userRepository.findByEmailIgnoreCase(invite.getEmail());
        User user;
        if (existingUser.isPresent()) {
            user = existingUser.get();
            if (invite.getRole() == com.roundrobin.domain.BoardMemberRole.ADMIN && user.getRole() != UserRole.ADMIN) {
                user.setRole(UserRole.ADMIN);
                user = userRepository.save(user);
            }
        } else {
            if (request.password() == null || request.password().isBlank()) {
                throw new IllegalArgumentException("Password is required when creating a new account from an invite");
            }
            String displayName = (request.name() != null && !request.name().isBlank())
                    ? request.name().trim()
                    : invite.getEmail().substring(0, invite.getEmail().indexOf('@'));
            UserRole userRole = invite.getRole() == com.roundrobin.domain.BoardMemberRole.ADMIN
                    ? UserRole.ADMIN
                    : UserRole.USER;
            user = userRepository.save(User.builder()
                    .email(invite.getEmail())
                    .name(displayName)
                    .passwordHash(passwordEncoder.encode(request.password()))
                    .role(userRole)
                    .build());
        }

        Board board = invite.getBoard();
        BoardMember member = boardMemberRepository.findByBoardIdAndUserId(board.getId(), user.getId())
                .orElse(BoardMember.builder().board(board).user(user).build());
        member.setRole(invite.getRole());
        boardMemberRepository.save(member);

        invite.setStatus(TeamInviteStatus.ACCEPTED);
        teamInviteRepository.save(invite);

        String jwt = jwtService.generateToken(user);
        return new AuthResponse(jwt, "Bearer", jwtService.getExpirationSeconds(), DtoMapper.toUserSummary(user));
    }

    @Transactional(readOnly = true)
    public List<BoardMemberResponse> listMembers(UUID boardId) {
        if (!boardRepository.existsById(boardId)) {
            throw new ResourceNotFoundException("Board not found: " + boardId);
        }
        return boardMemberRepository.findWithUserByBoardId(boardId).stream()
                .map(m -> new BoardMemberResponse(
                        m.getId(),
                        m.getBoard().getId(),
                        m.getUser().getId(),
                        m.getUser().getEmail(),
                        m.getUser().getName(),
                        m.getRole(),
                        m.getJoinedAt()
                ))
                .toList();
    }

    @Transactional
    public void removeMember(UUID userId, UUID boardId) {
        if (boardId != null) {
            if (boardMemberRepository.findByBoardIdAndUserId(boardId, userId).isEmpty()) {
                throw new ResourceNotFoundException("Board member not found for user: " + userId);
            }
            boardMemberRepository.deleteByBoardIdAndUserId(boardId, userId);
        } else {
            long removed = boardMemberRepository.deleteByUserId(userId);
            if (removed == 0) {
                throw new ResourceNotFoundException("No board memberships found for user: " + userId);
            }
        }
    }

    private String generateSecureToken() {
        byte[] bytes = new byte[24];
        SECURE_RANDOM.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }
}
