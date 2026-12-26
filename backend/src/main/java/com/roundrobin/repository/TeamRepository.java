package com.roundrobin.repository;

import com.roundrobin.domain.Team;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TeamRepository extends JpaRepository<Team, UUID> {
    List<Team> findByBoardIdOrderByNameAsc(UUID boardId);
    boolean existsByBoardIdAndNameIgnoreCase(UUID boardId, String name);
}
