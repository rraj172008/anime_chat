package com.animechat.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "story_progress")
public class StoryProgress {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    @Column(name = "story_slug", nullable = false, updatable = false, length = 80)
    private String storySlug;

    @Column(name = "episode_number", nullable = false)
    private int episodeNumber;

    @Column(name = "scene_key", nullable = false, length = 80)
    private String sceneKey;

    @Column(nullable = false, length = 1000)
    private String flags = "";

    @Column(name = "ai_turns", nullable = false)
    private int aiTurns;

    @Column(nullable = false)
    private int steps;

    @Column(nullable = false, length = 16)
    private String status = "IN_PROGRESS";

    @Column(nullable = false)
    private int completions;

    @Column(name = "last_ending_key", length = 80)
    private String lastEndingKey;

    @Column(name = "checkpoint_episode", nullable = false)
    private int checkpointEpisode = 1;

    @Column(name = "checkpoint_flags", nullable = false, length = 1000)
    private String checkpointFlags = "";

    @Column(name = "started_at", insertable = false, updatable = false)
    private Instant startedAt;

    @Column(name = "updated_at", insertable = false, updatable = false)
    private Instant updatedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    protected StoryProgress() {}

    public StoryProgress(Long userId, String storySlug) { this.userId = userId; this.storySlug = storySlug; }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getStorySlug() { return storySlug; }
    public int getEpisodeNumber() { return episodeNumber; }
    public String getSceneKey() { return sceneKey; }
    public String getFlags() { return flags; }
    public int getAiTurns() { return aiTurns; }
    public void setAiTurns(int v) { this.aiTurns = v; }
    public int getSteps() { return steps; }
    public void setSteps(int v) { this.steps = v; }
    public String getStatus() { return status; }
    public void setStatus(String v) { this.status = v; }
    public int getCompletions() { return completions; }
    public void setCompletions(int v) { this.completions = v; }
    public String getLastEndingKey() { return lastEndingKey; }
    public void setLastEndingKey(String v) { this.lastEndingKey = v; }
    public int getCheckpointEpisode() { return checkpointEpisode; }
    public String getCheckpointFlags() { return checkpointFlags; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant v) { this.completedAt = v; }
    public boolean isCompleted() { return "COMPLETED".equals(status); }

    public void moveTo(int episode, String scene, String flagsCsv) {
        this.episodeNumber = episode; this.sceneKey = scene; this.flags = flagsCsv; this.aiTurns = 0;
    }
    public void setCheckpoint(int episode, String flagsCsv) {
        this.checkpointEpisode = episode; this.checkpointFlags = flagsCsv;
    }
}
