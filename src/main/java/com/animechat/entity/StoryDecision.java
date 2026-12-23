package com.animechat.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "story_decisions")
public class StoryDecision {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "progress_id", nullable = false, updatable = false)
    private Long progressId;

    @Column(name = "episode_number", nullable = false, updatable = false)
    private int episodeNumber;

    @Column(name = "scene_key", nullable = false, updatable = false, length = 80)
    private String sceneKey;

    @Column(name = "choice_index", nullable = false, updatable = false)
    private int choiceIndex;

    @Column(name = "choice_label", nullable = false, updatable = false, length = 300)
    private String choiceLabel;

    @Column(updatable = false, length = 80)
    private String flag;

    @Column(name = "bond_with", updatable = false, length = 80)
    private String bondWith;

    @Column(name = "bond_delta", nullable = false, updatable = false)
    private int bondDelta;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    protected StoryDecision() {}

    public StoryDecision(Long progressId, int episodeNumber, String sceneKey, int choiceIndex,
                         String choiceLabel, String flag, String bondWith, int bondDelta) {
        this.progressId = progressId; this.episodeNumber = episodeNumber; this.sceneKey = sceneKey;
        this.choiceIndex = choiceIndex;
        this.choiceLabel = choiceLabel.length() > 300 ? choiceLabel.substring(0, 300) : choiceLabel;
        this.flag = flag; this.bondWith = bondWith; this.bondDelta = bondDelta;
    }

    public Long getId() { return id; }
    public Long getProgressId() { return progressId; }
    public int getEpisodeNumber() { return episodeNumber; }
    public String getSceneKey() { return sceneKey; }
    public String getChoiceLabel() { return choiceLabel; }
    public String getFlag() { return flag; }
    public String getBondWith() { return bondWith; }
    public int getBondDelta() { return bondDelta; }
    public Instant getCreatedAt() { return createdAt; }
}
