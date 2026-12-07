package com.animechat.service;

import com.animechat.ai.GeminiClient;
import com.animechat.ai.MemoryExtractor;
import com.animechat.ai.PromptBuilder;
import com.animechat.dto.MessageDto;
import com.animechat.dto.SendMessageResponse;
import com.animechat.entity.CharacterMemory;
import com.animechat.exception.ApiException;
import com.animechat.service.ConversationService.ChatContext;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

@Service
public class ChatService {

    private final ConversationService conversations;
    private final GeminiClient gemini;
    private final PromptBuilder prompts;
    private final MemoryService memories;
    private final MemoryExtractor extractor;
    private final UsageLimitService limits;

    /** "userId:conversationId" pairs currently waiting on the AI. Keyed by user so nobody can lock another user's chat. */
    private final Set<String> inFlight = ConcurrentHashMap.newKeySet();

    public ChatService(ConversationService conversations, GeminiClient gemini, PromptBuilder prompts,
                       MemoryService memories, MemoryExtractor extractor, UsageLimitService limits) {
        this.conversations = conversations;
        this.gemini = gemini;
        this.prompts = prompts;
        this.memories = memories;
        this.extractor = extractor;
        this.limits = limits;
    }

    public SendMessageResponse send(Long userId, String username, Long conversationId, String content) {
        return guarded(userId, conversationId, () -> {
            ChatContext ctx = conversations.startTurn(userId, conversationId, content.trim());
            return reply(userId, username, ctx);
        });
    }

    public SendMessageResponse retry(Long userId, String username, Long conversationId) {
        return guarded(userId, conversationId,
                () -> reply(userId, username, conversations.startRetry(userId, conversationId)));
    }

    /** One reply at a time per conversation, then the usage limits. Both checks run before anything is saved. */
    private SendMessageResponse guarded(Long userId, Long conversationId, Supplier<SendMessageResponse> work) {
        String lock = userId + ":" + conversationId;
        if (!inFlight.add(lock)) {
            throw new ApiException(HttpStatus.CONFLICT, "Please wait for the character to finish replying.");
        }
        try {
            limits.checkChat(userId);
            return work.get();
        } finally {
            inFlight.remove(lock);
        }
    }

    private SendMessageResponse reply(Long userId, String username, ChatContext ctx) {
        Long characterId = ctx.character().getId();
        String userText = ctx.userMessage().content();

        List<CharacterMemory> remembered = memories.relevantFor(userId, characterId, userText);   // never throws
        String system = prompts.system(ctx.character(), username, remembered);
        List<GeminiClient.Turn> turns = prompts.turns(ctx.history());

        String text = gemini.generate(system, turns);                    // may throw GeminiException (503)
        MessageDto reply = conversations.saveReply(ctx.conversationId(), text);

        extractor.extractAsync(userId, characterId, ctx.conversationId(), userText, reply.content());
        return new SendMessageResponse(ctx.userMessage(), reply);
    }
}