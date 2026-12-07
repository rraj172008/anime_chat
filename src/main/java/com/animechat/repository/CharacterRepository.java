package com.animechat.repository;

import com.animechat.entity.AnimeCharacter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CharacterRepository extends JpaRepository<AnimeCharacter, Long> {

    List<AnimeCharacter> findByActiveTrueOrderByNameAsc();

    Optional<AnimeCharacter> findByIdAndActiveTrue(Long id);

    /** Pattern must already be lower-case and wrapped in %...%, with '!' as the escape character. */
    @Query("""
           select c from AnimeCharacter c
           where c.active = true and (
                 lower(c.name) like :p escape '!'
              or lower(c.animeTitle) like :p escape '!'
              or lower(c.shortDescription) like :p escape '!')
           order by c.name
           """)
    List<AnimeCharacter> search(@Param("p") String pattern);
}