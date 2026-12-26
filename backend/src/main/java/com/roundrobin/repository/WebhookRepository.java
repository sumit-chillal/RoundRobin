package com.roundrobin.repository;

import com.roundrobin.domain.Webhook;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface WebhookRepository extends JpaRepository<Webhook, UUID> {
    List<Webhook> findByBoardIdAndActiveTrue(UUID boardId);
    List<Webhook> findByBoardIdOrderByCreatedAtDesc(UUID boardId);
}
