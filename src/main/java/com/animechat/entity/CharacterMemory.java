package com.animechat.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "character_memories")
public class CharacterMemory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    @Column(name = "character_id", nullable = false, updatable = false)
    private Long characterId;

    @Column(name = "fact_key", nullable = false, length = 60)
    private String factKey;

    @Column(name = "fact_value", nullable = false, length = 500)
    private String factValue;

    @Column(nullable = false)
    private int importance;

    @Column(name = "source_conversation_id", nullable = false)
    private Long sourceConversationId;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", insertable = false, updatable = false)
    private Instant updatedAt;

    protected CharacterMemory() {}

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public Long getCharacterId() { return characterId; }
    public String getFactKey() { return factKey; }
    public String getFactValue() { return factValue; }
    public int getImportance() { return importance; }
    public Long getSourceConversationId() { return sourceConversationId; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}