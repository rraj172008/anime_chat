package com.animechat.service;

import com.animechat.dto.*;
import com.animechat.entity.*;
import com.animechat.exception.ApiException;
import com.animechat.repository.CharacterRepository;
import com.animechat.repository.ConversationRepository;
import com.animechat.repository.MessageRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Database work for chats. Every method is scoped to the authenticated user's id. */
@Service
public class ConversationService {

    static final int HISTORY_LIMIT = 30;
    static final String DEFAULT_TITLE = "New chat";

    /** Everything ChatService needs after the database part of a turn is done. */
    public record ChatContext(Long conversationId, AnimeCharacter character,
                              MessageDto userMessage, List<Message> history) {}

    private final ConversationRepository conversations;
    private final MessageRepository messages;
    private final CharacterRepository characters;

    @PersistenceContext
    private EntityManager em;

    public ConversationService(ConversationRepository conversations, MessageRepository messages,
                               CharacterRepository characters) {
        this.conversations = conversations;
        this.messages = messages;
        this.characters = characters;
    }

    @Transactional(readOnly = true)
    public List<ConversationSummary> list(Long userId) {
        return conversations.findAllForUser(userId).stream().map(ConversationSummary::from).toList();
    }

    @Transactional(readOnly = true)
    public ConversationSummary get(Long userId, Long id) {
        return ConversationSummary.from(owned(userId, id));
    }

    @Transactional
    public ConversationSummary create(Long userId, Long characterId) {
        AnimeCharacter ch = characters.findByIdAndActiveTrue(characterId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Character not found"));
        Conversation c = conversations.saveAndFlush(new Conversation(userId, ch, DEFAULT_TITLE));
        em.refresh(c);                       // load DB-generated timestamps
        return ConversationSummary.from(c);
    }

    @Transactional(readOnly = true)
    public MessagesPage page(Long userId, Long id, Long before, int limit) {
        owned(userId, id);
        int n = Math.max(1, Math.min(limit, 100));
        PageRequest p = PageRequest.of(0, n + 1);
        List<Message> rows = before == null
                ? messages.findByConversationIdOrderByIdDesc(id, p)
                : messages.findByConversationIdAndIdLessThanOrderByIdDesc(id, before, p);
        boolean more = rows.size() > n;
        List<Message> slice = new ArrayList<>(more ? rows.subList(0, n) : rows);
        Collections.reverse(slice);
        return new MessagesPage(slice.stream().map(MessageDto::from).toList(), more);
    }

    /** Deletes the chat. The database cascades to its messages (and, from Part 4A, memories derived from it). */
    @Transactional
    public void delete(Long userId, Long id) {
        conversations.delete(owned(userId, id));
    }

    /** Saves the user's message and returns what is needed to ask the AI for a reply. */
    @Transactional
    public ChatContext startTurn(Long userId, Long id, String content) {
        Conversation c = owned(userId, id);
        requireAvailable(c);
        Message saved = messages.save(new Message(id, MessageRole.USER, content));
        if (DEFAULT_TITLE.equals(c.getTitle())) c.setTitle(makeTitle(content));
        conversations.touch(id);
        return new ChatContext(id, c.getCharacter(), MessageDto.from(saved), recent(id));
    }

    /** For "Retry": valid only when the latest message is a user message that never got a reply. */
    @Transactional(readOnly = true)
    public ChatContext startRetry(Long userId, Long id) {
        Conversation c = owned(userId, id);
        requireAvailable(c);
        List<Message> history = recent(id);
        Message last = history.isEmpty() ? null : history.get(history.size() - 1);
        if (last == null || last.getRole() != MessageRole.USER) {
            throw new ApiException(HttpStatus.CONFLICT, "There is nothing to retry");
        }
        return new ChatContext(id, c.getCharacter(), MessageDto.from(last), history);
    }

    @Transactional
    public MessageDto saveReply(Long id, String text) {
        if (!conversations.existsById(id)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "This conversation was deleted");
        }
        try {
            Message saved = messages.saveAndFlush(new Message(id, MessageRole.CHARACTER, text));
            conversations.touch(id);
            return MessageDto.from(saved);
        } catch (DataIntegrityViolationException e) {      // deleted while the AI was thinking
            throw new ApiException(HttpStatus.NOT_FOUND, "This conversation was deleted");
        }
    }

    // ---- helpers ----

    private Conversation owned(Long userId, Long id) {
        return conversations.findOwned(id, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Conversation not found"));
    }

    private static void requireAvailable(Conversation c) {
        if (!c.getCharacter().isActive()) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "This character is no longer available. You can start a new chat with another character.");
        }
    }

    private List<Message> recent(Long id) {
        List<Message> desc = new ArrayList<>(
                messages.findByConversationIdOrderByIdDesc(id, PageRequest.of(0, HISTORY_LIMIT)));
        Collections.reverse(desc);
        return desc;
    }

    private static String makeTitle(String content) {
        String t = content.replaceAll("\\s+", " ").trim();
        return t.length() > 60 ? t.substring(0, 57) + "..." : t;
    }
}