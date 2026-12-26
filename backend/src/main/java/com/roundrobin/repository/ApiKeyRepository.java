package com.roundrobin.repository;

import com.roundrobin.domain.ApiKey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApiKeyRepository extends JpaRepository<ApiKey, UUID> {

    @Query("SELECT k FROM ApiKey k JOIN FETCH k.board WHERE k.keyHash = :keyHash AND k.active = true")
    Optional<ApiKey> findActiveWithBoardByKeyHash(@Param("keyHash") String keyHash);

    List<ApiKey> findByBoardIdOrderByCreatedAtDesc(UUID boardId);
}
