package com.animechat.dto;

import java.util.List;

public record StatsResponse(long users, long newUsers7d, long characters, long conversations,
                            long messages, long memories, List<TopCharacter> topCharacters) {

    public record TopCharacter(String name, long conversations) {}
}