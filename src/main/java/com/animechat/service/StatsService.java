package com.animechat.service;

import com.animechat.dto.StatsResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class StatsService {

    private final JdbcTemplate jdbc;

    public StatsService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Transactional(readOnly = true)
    public StatsResponse load() {
        List<StatsResponse.TopCharacter> top = jdbc.query("""
                SELECT c.name, COUNT(v.id) AS n
                FROM characters c LEFT JOIN conversations v ON v.character_id = c.id
                GROUP BY c.id, c.name
                ORDER BY n DESC, c.name
                LIMIT 5
                """, (rs, i) -> new StatsResponse.TopCharacter(rs.getString("name"), rs.getLong("n")));

        return new StatsResponse(
                count("SELECT COUNT(*) FROM users WHERE role = 'USER'"),
                count("SELECT COUNT(*) FROM users WHERE role = 'USER' AND created_at >= NOW() - INTERVAL 7 DAY"),
                count("SELECT COUNT(*) FROM characters"),
                count("SELECT COUNT(*) FROM conversations"),
                count("SELECT COUNT(*) FROM messages"),
                count("SELECT COUNT(*) FROM character_memories"),
                top);
    }

    private long count(String sql) {
        Long n = jdbc.queryForObject(sql, Long.class);
        return n == null ? 0 : n;
    }
}