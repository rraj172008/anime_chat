package com.animechat.repository;

import com.animechat.entity.Message;
import com.animechat.entity.MessageRole;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {

    List<Message> findByConversationIdOrderByIdDesc(Long conversationId, Pageable page);

    List<Message> findByConversationIdAndIdLessThanOrderByIdDesc(Long conversationId, Long before, Pageable page);

    /** Messages the user sent since the given time, across all their conversations. */
    @Query("select count(m) from Message m, Conversation c " +
           "where m.conversationId = c.id and c.userId = :uid and m.role = :role and m.createdAt >= :since")
    long countUserMessagesSince(@Param("uid") Long userId, @Param("role") MessageRole role,
                                @Param("since") Instant since);
}