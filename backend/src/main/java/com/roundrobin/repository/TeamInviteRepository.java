package com.roundrobin.repository;

import com.roundrobin.domain.TeamInvite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TeamInviteRepository extends JpaRepository<TeamInvite, UUID> {

    @Query("SELECT i FROM TeamInvite i JOIN FETCH i.board WHERE i.token = :token")
    Optional<TeamInvite> findWithBoardByToken(@Param("token") String token);

    List<TeamInvite> findByBoardIdOrderByCreatedAtDesc(UUID boardId);
}
