package com.roundrobin.repository;

import com.roundrobin.domain.ProjectView;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ProjectViewRepository extends JpaRepository<ProjectView, UUID> {
    List<ProjectView> findByBoardIdOrderByCreatedAtAsc(UUID boardId);
}
