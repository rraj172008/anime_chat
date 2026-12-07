package com.animechat.controller;
import com.animechat.service.UsageLimitService;
import com.animechat.dto.*;
import com.animechat.security.AppUserDetails;
import com.animechat.service.ChatService;
import com.animechat.service.ConversationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/conversations")
public class ConversationController {

       private final ConversationService conversations;
    private final ChatService chat;
    private final UsageLimitService limits;

    public ConversationController(ConversationService conversations, ChatService chat, UsageLimitService limits) {
        this.conversations = conversations;
        this.chat = chat;
        this.limits = limits;
    }

    @GetMapping
    public List<ConversationSummary> list(@AuthenticationPrincipal AppUserDetails me) {
        return conversations.list(me.getId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ConversationSummary create(@AuthenticationPrincipal AppUserDetails me,
                                      @Valid @RequestBody CreateConversationRequest r) {
                                                limits.checkCreateConversation(me.getId());
        return conversations.create(me.getId(), r.characterId());
        
    }

    @GetMapping("/{id}")
    public ConversationSummary get(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id) {
        return conversations.get(me.getId(), id);
    }

    @GetMapping("/{id}/messages")
    public MessagesPage messages(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id,
                                 @RequestParam(required = false) Long before,
                                 @RequestParam(defaultValue = "50") int limit) {
        return conversations.page(me.getId(), id, before, limit);
    }

    @PostMapping("/{id}/messages")
    public SendMessageResponse send(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id,
                                    @Valid @RequestBody SendMessageRequest r) {
        return chat.send(me.getId(), me.getUsername(), id, r.content());
    }

    @PostMapping("/{id}/retry")
    public SendMessageResponse retry(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id) {
        return chat.retry(me.getId(), me.getUsername(), id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id) {
        conversations.delete(me.getId(), id);
    }
}