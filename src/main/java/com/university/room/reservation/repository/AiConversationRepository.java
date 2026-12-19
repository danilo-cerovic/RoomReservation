package com.university.room.reservation.repository;

import com.university.room.reservation.model.AiConversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

public interface AiConversationRepository extends JpaRepository<AiConversation, Long> {

    Optional<AiConversation> findByConversationId(String conversationId);

    Optional<AiConversation> findByConversationIdAndUserId(String conversationId, Long userId);

    @Transactional
    @Modifying
    @Query(value = """
            INSERT INTO ai_conversation (conversation_id, user_id, created_at, updated_at)
            VALUES (:conversationId, :userId, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            ON DUPLICATE KEY UPDATE id = id
            """, nativeQuery = true)
    void createIfAbsent(@Param("conversationId") String conversationId, @Param("userId") Long userId);
}
