package com.roundrobin.repository;

import com.roundrobin.domain.Board;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface BoardRepository extends JpaRepository<Board, UUID> {
    Optional<Board> findBySlug(String slug);
    Optional<Board> findByCustomDomainIgnoreCase(String customDomain);
    boolean existsBySlug(String slug);
    boolean existsByCustomDomainIgnoreCase(String customDomain);
    boolean existsByCustomDomainIgnoreCaseAndIdNot(String customDomain, UUID id);
}
