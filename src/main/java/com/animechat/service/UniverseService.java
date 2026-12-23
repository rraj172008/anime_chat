package com.animechat.service;

import com.animechat.dto.CharacterSummary;
import com.animechat.dto.StoryDtos.StoryList;
import com.animechat.dto.UniverseDtos.*;
import com.animechat.entity.AnimeCharacter;
import com.animechat.entity.Role;
import com.animechat.repository.CharacterRepository;
import com.animechat.security.AppUserDetails;
import com.animechat.story.ScoreRules;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.function.Supplier;

/** The dashboard: read only, no tables of its own. Each part is loaded separately so one problem never blanks the page. */
@Service
public class UniverseService {

    private static final Logger log = LoggerFactory.getLogger(UniverseService.class);

    private final StoryService stories;
    private final CharacterRepository characters;
    private final JdbcTemplate jdbc;

    public UniverseService(StoryService stories, CharacterRepository characters, JdbcTemplate jdbc) {
        this.stories = stories; this.characters = characters; this.jdbc = jdbc;
    }

    private static <T> T safe(String part, Supplier<T> s, T fallback) {
        try { return s.get(); }
        catch (RuntimeException e) { log.warn("Dashboard part '{}' skipped: {}", part, e.getMessage()); return fallback; }
    }

    public Dashboard load(AppUserDetails me) {
        Long uid = me.getId();
        boolean admin = me.getRole() == Role.ADMIN;
        StoryList list = safe("stories", () -> stories.list(uid, admin), new StoryList(ScoreRules.score(0, 0, 0, 0), List.of(), false, 0));

        Map<Long, Integer> msgs = new LinkedHashMap<>();
        safe("messages", () -> {
            jdbc.query("SELECT c.character_id, COUNT(*) AS n FROM messages m JOIN conversations c ON c.id = m.conversation_id "
                    + "WHERE c.user_id = ? AND m.role = 'USER' GROUP BY c.character_id ORDER BY n DESC",
                    rs -> { msgs.put(rs.getLong(1), rs.getInt(2)); }, uid);
            return 0;
        }, 0);
        int chats = safe("chats", () -> {
            Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM conversations WHERE user_id = ?", Integer.class, uid);
            return n == null ? 0 : n;
        }, 0);
        int days = safe("days", () -> {
            Timestamp t = jdbc.queryForObject("SELECT created_at FROM users WHERE id = ?", Timestamp.class, uid);
            return t == null ? 1 : (int) Math.max(1, Duration.between(t.toInstant(), Instant.now()).toDays() + 1);
        }, 1);

        List<TopCharacter> top = safe("characters", () -> {
            Map<Long, AnimeCharacter> byId = new HashMap<>();
            characters.findAllById(msgs.keySet()).forEach(c -> { if (c.isActive()) byId.put(c.getId(), c); });
            List<TopCharacter> out = new ArrayList<>();
            msgs.forEach((id, n) -> {
                AnimeCharacter c = byId.get(id);
                if (c != null && out.size() < 6) out.add(new TopCharacter(id, c.getName(), c.getAnimeTitle(), CharacterSummary.imageUrl(c), n));
            });
            return out;
        }, List.<TopCharacter>of());

        LastChat last = safe("last chat", () -> {
            List<Object[]> r = jdbc.query("SELECT id, character_id, title FROM conversations WHERE user_id = ? ORDER BY updated_at DESC, id DESC LIMIT 1",
                    (rs, i) -> new Object[]{rs.getLong(1), rs.getLong(2), rs.getString(3)}, uid);
            if (r.isEmpty()) return null;
            return characters.findByIdAndActiveTrue((Long) r.get(0)[1])
                    .map(c -> new LastChat((Long) r.get(0)[0], c.getName(), CharacterSummary.imageUrl(c), (String) r.get(0)[2])).orElse(null);
        }, null);

        int sent = msgs.values().stream().mapToInt(Integer::intValue).sum();
        return new Dashboard(me.getUsername(), me.getAvatarUrl(), admin, new Stats(chats, sent, days), list.score(), list.stories(), last, top);
    }
}
