package com.animechat.dto;

import com.animechat.entity.CharacterMemory;
import java.time.Instant;

public record MemoryDto(Long id, String key, String value, int importance, Instant updatedAt) {
    public static MemoryDto from(CharacterMemory m) {
        return new MemoryDto(m.getId(), m.getFactKey(), m.getFactValue(), m.getImportance(), m.getUpdatedAt());
    }
}