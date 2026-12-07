package com.animechat.service;

import com.animechat.dto.MemoryDto;
import com.animechat.entity.CharacterMemory;
import com.animechat.exception.ApiException;
import com.animechat.repository.MemoryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class MemoryService {

    private static final Logger log = LoggerFactory.getLogger(MemoryService.class);

    static final int PROMPT_LIMIT = 30;
    static final int EXTRACTION_CONTEXT_LIMIT = 50;
    static final int MAX_FACTS = 200;

    /** One validated change proposed by the extractor. */
    public record MemoryOp(boolean delete, String key, String value, int importance) {}

    private final MemoryRepository repo;
    private final boolean enabled;

    public MemoryService(MemoryRepository repo, @Value("${app.memory.enabled:true}") boolean enabled) {
        this.repo = repo;
        this.enabled = enabled;
    }

    public boolean isEnabled() { return enabled; }

    /** Memories to inject into the prompt: relevant matches first, then the most important and recent. Never throws. */
    public List<CharacterMemory> relevantFor(Long userId, Long characterId, String message) {
        if (!enabled) return List.of();
        Map<Long, CharacterMemory> out = new LinkedHashMap<>();
        try {
            String q = message == null ? "" : (message.length() > 500 ? message.substring(0, 500) : message);
            if (!q.isBlank()) {
                for (CharacterMemory m : repo.searchRelevant(userId, characterId, q)) out.putIfAbsent(m.getId(), m);
            }
        } catch (RuntimeException e) {
            log.debug("Memory search skipped: {}", e.getMessage());
        }
        try {
            for (CharacterMemory m : repo.findByUserIdAndCharacterIdOrderByImportanceDescUpdatedAtDescIdDesc(
                    userId, characterId, PageRequest.of(0, PROMPT_LIMIT))) {
                if (out.size() >= PROMPT_LIMIT) break;
                out.putIfAbsent(m.getId(), m);
            }
        } catch (RuntimeException e) {
            log.warn("Could not load memories: {}", e.getMessage());
        }
        List<CharacterMemory> list = new ArrayList<>(out.values());
        return list.size() > PROMPT_LIMIT ? list.subList(0, PROMPT_LIMIT) : list;
    }

    /** Existing facts shown to the extractor so it reuses keys when a fact changes. */
    public List<CharacterMemory> forExtraction(Long userId, Long characterId) {
        return repo.findByUserIdAndCharacterIdOrderByImportanceDescUpdatedAtDescIdDesc(
                userId, characterId, PageRequest.of(0, EXTRACTION_CONTEXT_LIMIT));
    }

    /**
     * Applies validated changes atomically. If the source conversation was deleted meanwhile, the foreign key
     * rejects the write and the whole transaction rolls back, which is exactly the right outcome.
     */
    @Transactional
    public int apply(Long userId, Long characterId, Long conversationId, List<MemoryOp> ops) {
        long count = repo.countByUserIdAndCharacterId(userId, characterId);
        int changed = 0;
        for (MemoryOp op : ops) {
            if (op.delete()) {
                int n = repo.deleteFact(userId, characterId, op.key());
                count = Math.max(0, count - n);
                changed += n;
                continue;
            }
            boolean exists = repo.existsByUserIdAndCharacterIdAndFactKey(userId, characterId, op.key());
            if (!exists && count >= MAX_FACTS) continue;
            repo.upsert(userId, characterId, op.key(), op.value(), op.importance(), conversationId);
            if (!exists) count++;
            changed++;
        }
        return changed;
    }

    // ---- user-facing management ----

    @Transactional(readOnly = true)
    public List<MemoryDto> list(Long userId, Long characterId) {
        return repo.findByUserIdAndCharacterIdOrderByUpdatedAtDescIdDesc(userId, characterId)
                .stream().map(MemoryDto::from).toList();
    }

    @Transactional
    public void delete(Long userId, Long memoryId) {
        if (repo.deleteOwned(memoryId, userId) == 0) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Memory not found");
        }
    }

    @Transactional
    public void deleteAll(Long userId, Long characterId) {
        repo.deleteAllFor(userId, characterId);
    }
}