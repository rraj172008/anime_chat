package com.animechat.repository;

import com.animechat.entity.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ConversationRepository extends JpaRepository<Conversation, Long> {

    @Query("select c from Conversation c join fetch c.character " +
           "where c.userId = :uid order by c.updatedAt desc, c.id desc")
    List<Conversation> findAllForUser(@Param("uid") Long userId);

    @Query("select c from Conversation c join fetch c.character " +
           "where c.id = :id and c.userId = :uid")
    Optional<Conversation> findOwned(@Param("id") Long id, @Param("uid") Long userId);

    /** MySQL only bumps updated_at when the conversation row itself changes, so new messages touch it. */
    @Modifying
    @Query(value = "UPDATE conversations SET updated_at = CURRENT_TIMESTAMP WHERE id = :id", nativeQuery = true)
    void touch(@Param("id") Long id);
}