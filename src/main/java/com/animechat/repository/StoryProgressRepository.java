package com.animechat.repository;

import com.animechat.entity.StoryProgress;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StoryProgressRepository extends JpaRepository<StoryProgress, Long> {

    Optional<StoryProgress> findByUserIdAndStorySlug(Long userId, String storySlug);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from StoryProgress p where p.userId = :u and p.storySlug = :s")
    Optional<StoryProgress> lock(@Param("u") Long userId, @Param("s") String slug);

    List<StoryProgress> findByUserIdOrderByUpdatedAtDesc(Long userId);
}
