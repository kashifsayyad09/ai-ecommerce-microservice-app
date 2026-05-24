package com.ecommerce.ai.repository;

import com.ecommerce.ai.model.ChatMessage;
import com.ecommerce.ai.model.ChatSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, UUID> {

    List<ChatMessage> findBySessionOrderByCreatedAtAsc(ChatSession session);

    @Query("SELECT cm FROM ChatMessage cm WHERE cm.session.id = :sessionId " +
           "ORDER BY cm.createdAt DESC LIMIT :limit")
    List<ChatMessage> findRecentMessages(
        @Param("sessionId") UUID sessionId,
        @Param("limit") int limit);

    @Query("SELECT SUM(cm.tokenCount) FROM ChatMessage cm " +
           "WHERE cm.session.id = :sessionId")
    Long sumTokensBySessionId(@Param("sessionId") UUID sessionId);

    @Query("SELECT AVG(cm.responseTimeMs) FROM ChatMessage cm " +
           "WHERE cm.role = 'ASSISTANT' AND cm.session.userId = :userId")
    Double avgResponseTimeByUser(@Param("userId") String userId);

    void deleteBySession(ChatSession session);
}
