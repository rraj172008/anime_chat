package com.animechat.repository;

import com.animechat.entity.StoryDecision;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StoryDecisionRepository extends JpaRepository<StoryDecision, Long> {
    List<StoryDecision> findByProgressIdOrderByIdAsc(Long progressId);
    long countByProgressId(Long progressId);
}
