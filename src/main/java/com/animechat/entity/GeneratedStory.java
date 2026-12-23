package com.animechat.entity;

import jakarta.persistence.*;
import java.time.Instant;

/** A Wild Card story written by the AI for one player. Only that player can see it. */
@Entity
@Table(name = "generated_stories")
public class GeneratedStory {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    @Column(nullable = false, updatable = false, length = 80)
    private String slug;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false)
    private String content;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    protected GeneratedStory() {}

    public GeneratedStory(Long userId, String slug, String title, String content) {
        this.userId = userId; this.slug = slug; this.title = title; this.content = content;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getSlug() { return slug; }
    public String getTitle() { return title; }
    public String getContent() { return content; }
    public Instant getCreatedAt() { return createdAt; }
}
