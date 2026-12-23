package com.animechat.repository;

import com.animechat.entity.StoryEnding;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StoryEndingRepository extends JpaRepository<StoryEnding, Long> {
    boolean existsByUserIdAndStorySlugAndEndingKey(Long userId, String storySlug, String endingKey);
    List<StoryEnding> findByUserId(Long userId);
}
