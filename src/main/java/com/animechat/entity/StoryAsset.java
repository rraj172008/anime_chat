package com.animechat.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "story_assets")
public class StoryAsset {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "asset_key", nullable = false, updatable = false, length = 80)
    private String assetKey;

    @Column(nullable = false, length = 500)
    private String url;

    @Column(length = 200)
    private String credit;

    protected StoryAsset() {}

    public StoryAsset(String assetKey, String url, String credit) {
        this.assetKey = assetKey; this.url = url; this.credit = credit;
    }

    public Long getId() { return id; }
    public String getAssetKey() { return assetKey; }
    public String getUrl() { return url; }
    public String getCredit() { return credit; }
    public void set(String url, String credit) { this.url = url; this.credit = credit; }
}
