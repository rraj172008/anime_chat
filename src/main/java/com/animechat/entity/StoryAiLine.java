package com.animechat.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "story_ai_lines")
public class StoryAiLine {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "progress_id", nullable = false, updatable = false)
    private Long progressId;

    @Column(name = "episode_number", nullable = false, updatable = false)
    private int episodeNumber;

    @Column(name = "scene_key", nullable = false, updatable = false, length = 80)
    private String sceneKey;

    /** USER or CHARACTER. */
    @Column(nullable = false, updatable = false, length = 10)
    private String role;

    @Column(nullable = false, updatable = false)
    private String content;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    protected StoryAiLine() {}

    public StoryAiLine(Long progressId, int episodeNumber, String sceneKey, String role, String content) {
        this.progressId = progressId; this.episodeNumber = episodeNumber; this.sceneKey = sceneKey;
        this.role = role; this.content = content;
    }

    public Long getId() { return id; }
    public String getRole() { return role; }
    public String getContent() { return content; }
}
