package com.animechat.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "characters")
public class AnimeCharacter {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "anime_title", nullable = false, length = 150)
    private String animeTitle;

    @Column(name = "image_filename", length = 100)
    private String imageFilename;

    @Column(name = "short_description", nullable = false, length = 300)
    private String shortDescription;

    @Column(name = "personality_traits", nullable = false)
    private String personalityTraits;

    @Column(nullable = false)
    private String background;

    @Column(name = "speaking_style", nullable = false)
    private String speakingStyle;

    @Column(name = "behaviour_instructions", nullable = false)
    private String behaviourInstructions;

    @Column(name = "example_dialogue", nullable = false)
    private String exampleDialogue;

    @Column(name = "system_prompt", nullable = false)
    private String systemPrompt;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "voice_name", length = 120)
    private String voiceName;

    @Column(name = "voice_style", length = 200)
    private String voiceStyle;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", insertable = false, updatable = false)
    private Instant updatedAt;

    protected AnimeCharacter() {}

    public AnimeCharacter(String name, String animeTitle, String shortDescription,
                          String personalityTraits, String background, String speakingStyle,
                          String behaviourInstructions, String exampleDialogue,
                          String systemPrompt, boolean active) {
        apply(name, animeTitle, shortDescription, personalityTraits, background,
              speakingStyle, behaviourInstructions, exampleDialogue, systemPrompt, active);
    }

    public void apply(String name, String animeTitle, String shortDescription,
                      String personalityTraits, String background, String speakingStyle,
                      String behaviourInstructions, String exampleDialogue,
                      String systemPrompt, boolean active) {
        this.name = name;
        this.animeTitle = animeTitle;
        this.shortDescription = shortDescription;
        this.personalityTraits = personalityTraits;
        this.background = background;
        this.speakingStyle = speakingStyle;
        this.behaviourInstructions = behaviourInstructions;
        this.exampleDialogue = exampleDialogue;
        this.systemPrompt = systemPrompt;
        this.active = active;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getAnimeTitle() { return animeTitle; }
    public String getImageFilename() { return imageFilename; }
    public void setImageFilename(String f) { this.imageFilename = f; }
    public String getShortDescription() { return shortDescription; }
    public String getPersonalityTraits() { return personalityTraits; }
    public String getBackground() { return background; }
    public String getSpeakingStyle() { return speakingStyle; }
    public String getBehaviourInstructions() { return behaviourInstructions; }
    public String getExampleDialogue() { return exampleDialogue; }
    public String getSystemPrompt() { return systemPrompt; }
    public boolean isActive() { return active; }
    public String getVoiceName() { return voiceName; }
    public String getVoiceStyle() { return voiceStyle; }
    public boolean hasVoice() { return voiceName != null && !voiceName.isBlank(); }
    public void setVoice(String name, String style) { this.voiceName = name; this.voiceStyle = style; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}