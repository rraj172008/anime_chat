package com.animechat.repository;

import com.animechat.entity.StoryAiLine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface StoryAiLineRepository extends JpaRepository<StoryAiLine, Long> {

    List<StoryAiLine> findByProgressIdAndEpisodeNumberAndSceneKeyOrderByIdAsc(Long progressId, int episode, String scene);

    @Modifying
    @Query("delete from StoryAiLine l where l.progressId = :p")
    void deleteAllFor(@Param("p") Long progressId);

    @Modifying
    @Query("delete from StoryAiLine l where l.progressId = :p and l.episodeNumber >= :e")
    void deleteFromEpisode(@Param("p") Long progressId, @Param("e") int episode);
}
