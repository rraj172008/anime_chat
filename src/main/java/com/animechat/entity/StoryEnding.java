package com.animechat.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "story_endings")
public class StoryEnding {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    @Column(name = "story_slug", nullable = false, updatable = false, length = 80)
    private String storySlug;

    @Column(name = "ending_key", nullable = false, updatable = false, length = 80)
    private String endingKey;

    @Column(name = "first_seen_at", insertable = false, updatable = false)
    private Instant firstSeenAt;

    protected StoryEnding() {}

    public StoryEnding(Long userId, String storySlug, String endingKey) {
        this.userId = userId; this.storySlug = storySlug; this.endingKey = endingKey;
    }

    public Long getUserId() { return userId; }
    public String getStorySlug() { return storySlug; }
    public String getEndingKey() { return endingKey; }
    public Instant getFirstSeenAt() { return firstSeenAt; }
}
