package com.animechat.service;

import com.animechat.dto.*;
import com.animechat.entity.AnimeCharacter;
import com.animechat.ai.VoiceCatalog;
import com.animechat.exception.ApiException;
import com.animechat.repository.CharacterRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Locale;

@Service
public class CharacterService {

    private final CharacterRepository repo;
    private final ImageService images;

    public CharacterService(CharacterRepository repo, ImageService images) {
        this.repo = repo;
        this.images = images;
    }

    // ---------- public (gallery) ----------

    @Transactional(readOnly = true)
    public List<CharacterSummary> search(String q) {
        List<AnimeCharacter> found;
        if (q == null || q.isBlank()) {
            found = repo.findByActiveTrueOrderByNameAsc();
        } else {
            String term = q.trim().toLowerCase(Locale.ROOT);
            if (term.length() > 100) term = term.substring(0, 100);
            found = repo.search("%" + escapeLike(term) + "%");
        }
        return found.stream().map(CharacterSummary::from).toList();
    }

    @Transactional(readOnly = true)
    public CharacterDetail getPublic(Long id) {
        return CharacterDetail.from(repo.findByIdAndActiveTrue(id).orElseThrow(CharacterService::notFound));
    }

    // ---------- admin ----------

    @Transactional(readOnly = true)
    public List<AdminCharacterResponse> listAll() {
        return repo.findAll(Sort.by("name")).stream().map(AdminCharacterResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public AdminCharacterResponse getAdmin(Long id) {
        return AdminCharacterResponse.from(find(id));
    }

    @Transactional
    public AdminCharacterResponse create(CharacterRequest r) {
        AnimeCharacter c = new AnimeCharacter(
                r.name().trim(), r.animeTitle().trim(), r.shortDescription().trim(),
                r.personalityTraits().trim(), r.background().trim(), r.speakingStyle().trim(),
                r.behaviourInstructions().trim(), r.exampleDialogue().trim(), r.systemPrompt().trim(),
                r.active() == null || r.active());
        applyVoice(c, r);
        return AdminCharacterResponse.from(repo.saveAndFlush(c));
    }

    @Transactional
    public AdminCharacterResponse update(Long id, CharacterRequest r) {
        AnimeCharacter c = find(id);
        c.apply(r.name().trim(), r.animeTitle().trim(), r.shortDescription().trim(),
                r.personalityTraits().trim(), r.background().trim(), r.speakingStyle().trim(),
                r.behaviourInstructions().trim(), r.exampleDialogue().trim(), r.systemPrompt().trim(),
                r.active() == null || r.active());
        applyVoice(c, r);
        return AdminCharacterResponse.from(repo.saveAndFlush(c));
    }

    /** Hard delete. The database cascades to this character's conversations, messages and memories. */
    @Transactional
    public void delete(Long id) {
        AnimeCharacter c = find(id);
        String image = c.getImageFilename();
        repo.delete(c);
        repo.flush();
        images.delete(image);
    }

    @Transactional
    public AdminCharacterResponse setImage(Long id, MultipartFile file) {
        AnimeCharacter c = find(id);                 // 404 before any file is written
        String newName = images.store(file);
        String oldName = c.getImageFilename();
        c.setImageFilename(newName);
        try {
            repo.saveAndFlush(c);
        } catch (RuntimeException e) {
            images.delete(newName);
            throw e;
        }
        images.delete(oldName);
        return AdminCharacterResponse.from(c);
    }

    @Transactional
    public AdminCharacterResponse clearImage(Long id) {
        AnimeCharacter c = find(id);
        String old = c.getImageFilename();
        c.setImageFilename(null);
        repo.saveAndFlush(c);
        images.delete(old);
        return AdminCharacterResponse.from(c);
    }

    // ---------- helpers ----------

    private AnimeCharacter find(Long id) {
        return repo.findById(id).orElseThrow(CharacterService::notFound);
    }

    /** Stores the optional voice. A blank voice name means the character is text only. */
    private static void applyVoice(AnimeCharacter c, CharacterRequest r) {
        String voice = r.voiceName() == null ? "" : r.voiceName().trim();
        String style = r.voiceStyle() == null ? "" : r.voiceStyle().replaceAll("\\s+", " ").trim();
        if (!voice.isEmpty() && !VoiceCatalog.isValid(voice)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unknown voice");
        }
        c.setVoice(voice.isEmpty() ? null : voice, style.isEmpty() || voice.isEmpty() ? null : style);
    }

    private static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "Character not found");
    }

    /** Escapes LIKE wildcards using '!' (matches the escape clause in CharacterRepository). */
    private static String escapeLike(String s) {
        return s.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }
}