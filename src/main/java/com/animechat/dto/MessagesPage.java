package com.animechat.dto;

import java.util.List;

/** Messages in chronological order. hasMore means older messages exist (pass the first id as "before"). */
public record MessagesPage(List<MessageDto> messages, boolean hasMore) {}