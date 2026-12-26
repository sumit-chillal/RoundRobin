package com.roundrobin.repository;

import com.roundrobin.domain.FeedbackAttachment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface FeedbackAttachmentRepository extends JpaRepository<FeedbackAttachment, UUID> {
    List<FeedbackAttachment> findByFeedbackItemIdOrderByCreatedAtAsc(UUID feedbackId);
}
