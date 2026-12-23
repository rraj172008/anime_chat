package com.animechat.repository;

import com.animechat.entity.StoryAsset;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StoryAssetRepository extends JpaRepository<StoryAsset, Long> {
    Optional<StoryAsset> findByAssetKey(String assetKey);
}
