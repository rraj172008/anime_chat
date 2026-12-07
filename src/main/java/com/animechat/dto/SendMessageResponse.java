package com.animechat.dto;

public record SendMessageResponse(MessageDto userMessage, MessageDto reply) {}