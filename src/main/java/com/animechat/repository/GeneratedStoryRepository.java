package com.animechat.repository;

import com.animechat.entity.GeneratedStory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GeneratedStoryRepository extends JpaRepository<GeneratedStory, Long> {
    List<GeneratedStory> findByUserIdOrderByIdAsc(Long userId);
    Optional<GeneratedStory> findBySlugAndUserId(String slug, Long userId);
    long countByUserId(Long userId);
}
