package com.roundrobin.repository;

import com.roundrobin.domain.BoardMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BoardMemberRepository extends JpaRepository<BoardMember, UUID> {

    Optional<BoardMember> findByBoardIdAndUserId(UUID boardId, UUID userId);

    @Query("SELECT m FROM BoardMember m JOIN FETCH m.user JOIN FETCH m.board WHERE m.board.id = :boardId ORDER BY m.joinedAt ASC")
    List<BoardMember> findWithUserByBoardId(@Param("boardId") UUID boardId);

    @Query("SELECT m FROM BoardMember m JOIN FETCH m.board WHERE m.user.id = :userId ORDER BY m.joinedAt ASC")
    List<BoardMember> findWithBoardByUserId(@Param("userId") UUID userId);

    void deleteByBoardIdAndUserId(UUID boardId, UUID userId);

    long deleteByUserId(UUID userId);
}
