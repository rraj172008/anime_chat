package com.animechat.controller;

import com.animechat.dto.ConversationSummary;
import com.animechat.entity.Conversation;
import com.animechat.exception.ApiException;
import com.animechat.repository.ConversationRepository;
import com.animechat.security.AppUserDetails;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

/** Lets players rename their own chats. */
@RestController
public class ConversationTitleController {

    public record TitleRequest(@NotBlank(message = "Give the chat a name") @Size(max = 60, message = "Use at most 60 characters") String title) {}

    private final ConversationRepository conversations;

    public ConversationTitleController(ConversationRepository conversations) { this.conversations = conversations; }

    @PutMapping("/api/conversations/{id}/title")
    @Transactional
    public ConversationSummary rename(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id, @Valid @RequestBody TitleRequest body) {
        Conversation c = conversations.findOwned(id, me.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Conversation not found"));
        String t = body.title().replaceAll("\\s+", " ").trim();
        if (t.isEmpty()) throw new ApiException(HttpStatus.BAD_REQUEST, "Give the chat a name");
        c.setTitle(t);
        return ConversationSummary.from(c);
    }
}
