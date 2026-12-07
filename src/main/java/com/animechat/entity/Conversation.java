package com.animechat.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "conversations")
public class Conversation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "character_id", nullable = false, updatable = false)
    private AnimeCharacter character;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", insertable = false, updatable = false)
    private Instant updatedAt;

    protected Conversation() {}

    public Conversation(Long userId, AnimeCharacter character, String title) {
        this.userId = userId;
        this.character = character;
        this.title = title;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public AnimeCharacter getCharacter() { return character; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}