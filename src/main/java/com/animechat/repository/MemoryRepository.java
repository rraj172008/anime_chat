package com.animechat.repository;

import com.animechat.entity.CharacterMemory;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MemoryRepository extends JpaRepository<CharacterMemory, Long> {

    List<CharacterMemory> findByUserIdAndCharacterIdOrderByImportanceDescUpdatedAtDescIdDesc(
            Long userId, Long characterId, Pageable page);

    List<CharacterMemory> findByUserIdAndCharacterIdOrderByUpdatedAtDescIdDesc(Long userId, Long characterId);

    long countByUserIdAndCharacterId(Long userId, Long characterId);

    boolean existsByUserIdAndCharacterIdAndFactKey(Long userId, Long characterId, String factKey);

    @Query(value = """
            SELECT * FROM character_memories
            WHERE user_id = :u AND character_id = :c
              AND MATCH(fact_key, fact_value) AGAINST (:q IN NATURAL LANGUAGE MODE)
            ORDER BY MATCH(fact_key, fact_value) AGAINST (:q IN NATURAL LANGUAGE MODE) DESC
            LIMIT 10
            """, nativeQuery = true)
    List<CharacterMemory> searchRelevant(@Param("u") Long userId, @Param("c") Long characterId,
                                         @Param("q") String query);

    /** Atomic insert-or-update on the (user, character, key) unique constraint. */
    @Modifying
    @Query(value = """
            INSERT INTO character_memories
              (user_id, character_id, fact_key, fact_value, importance, source_conversation_id)
            VALUES (:u, :c, :k, :v, :i, :s)
            ON DUPLICATE KEY UPDATE
              fact_value = VALUES(fact_value),
              importance = VALUES(importance),
              source_conversation_id = VALUES(source_conversation_id),
              updated_at = CURRENT_TIMESTAMP
            """, nativeQuery = true)
    int upsert(@Param("u") Long userId, @Param("c") Long characterId, @Param("k") String key,
               @Param("v") String value, @Param("i") int importance, @Param("s") Long conversationId);

    @Modifying
    @Query("delete from CharacterMemory m where m.userId = :u and m.characterId = :c and m.factKey = :k")
    int deleteFact(@Param("u") Long userId, @Param("c") Long characterId, @Param("k") String key);

    @Modifying
    @Query("delete from CharacterMemory m where m.id = :id and m.userId = :u")
    int deleteOwned(@Param("id") Long id, @Param("u") Long userId);

    @Modifying
    @Query("delete from CharacterMemory m where m.userId = :u and m.characterId = :c")
    int deleteAllFor(@Param("u") Long userId, @Param("c") Long characterId);
}