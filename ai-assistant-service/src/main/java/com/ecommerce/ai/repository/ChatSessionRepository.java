package com.ecommerce.ai.repository;

import com.ecommerce.ai.model.ChatSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ChatSessionRepository extends JpaRepository<ChatSession, UUID> {

    List<ChatSession> findByUserIdAndIsActiveTrueOrderByUpdatedAtDesc(String userId);

    Optional<ChatSession> findByIdAndUserId(UUID id, String userId);

    @Query("SELECT cs FROM ChatSession cs WHERE cs.userId = :userId " +
           "AND cs.sessionType = :type AND cs.isActive = true " +
           "ORDER BY cs.updatedAt DESC")
    List<ChatSession> findActiveSessionsByUserAndType(
        @Param("userId") String userId,
        @Param("type") ChatSession.SessionType type);

    @Query("SELECT COUNT(cs) FROM ChatSession cs WHERE cs.userId = :userId " +
           "AND cs.createdAt >= :since")
    Long countSessionsSince(@Param("userId") String userId,
                            @Param("since") LocalDateTime since);

    void deleteByIsActiveFalseAndUpdatedAtBefore(LocalDateTime threshold);
}
