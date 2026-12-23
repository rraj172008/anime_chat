package com.animechat.controller;

import com.animechat.dto.StoryDtos.*;
import com.animechat.entity.Role;
import com.animechat.security.AppUserDetails;
import com.animechat.service.StoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/stories")
public class StoryController {

    private final StoryService stories;

    public StoryController(StoryService stories) { this.stories = stories; }

    private static boolean admin(AppUserDetails me) { return me.getRole() == Role.ADMIN; }

    @GetMapping
    public StoryList list(@AuthenticationPrincipal AppUserDetails me) { return stories.list(me.getId(), admin(me)); }

    /** Wild Card: the AI writes a brand new story, only for this player. */
    @PostMapping("/wildcard")
    @ResponseStatus(HttpStatus.CREATED)
    public StorySummary wildcard(@AuthenticationPrincipal AppUserDetails me, @Valid @RequestBody WildcardRequest body) {
        return stories.createWildcard(me.getId(), body.idea());
    }

    @DeleteMapping("/{slug}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteWildcard(@AuthenticationPrincipal AppUserDetails me, @PathVariable String slug) {
        stories.deleteWildcard(me.getId(), slug);
    }

    @GetMapping("/{slug}/images")
    public ImageMap images(@AuthenticationPrincipal AppUserDetails me, @PathVariable String slug) {
        return stories.pictures(me.getId(), slug);
    }

    @PostMapping("/{slug}/start")
    public StoryState start(@AuthenticationPrincipal AppUserDetails me, @PathVariable String slug,
                            @RequestBody(required = false) StartRequest body) {
        return stories.start(me.getId(), slug, body != null && Boolean.TRUE.equals(body.restart()), admin(me));
    }

    @GetMapping("/{slug}/state")
    public StoryState state(@AuthenticationPrincipal AppUserDetails me, @PathVariable String slug) {
        return stories.state(me.getId(), slug);
    }

    @PostMapping("/{slug}/advance")
    public StoryState advance(@AuthenticationPrincipal AppUserDetails me, @PathVariable String slug,
                              @Valid @RequestBody AdvanceRequest body) {
        return stories.advance(me.getId(), slug, body.scene());
    }

    @PostMapping("/{slug}/choose")
    public StoryState choose(@AuthenticationPrincipal AppUserDetails me, @PathVariable String slug,
                             @Valid @RequestBody ChooseRequest body) {
        return stories.choose(me.getId(), slug, body.scene(), body.choice());
    }

    @PostMapping("/{slug}/talk")
    public StoryState talk(@AuthenticationPrincipal AppUserDetails me, @PathVariable String slug,
                           @Valid @RequestBody TalkRequest body) {
        return stories.talk(me.getId(), me.getUsername(), slug, body.scene(), body.text());
    }

    @PostMapping("/{slug}/restart-episode")
    public StoryState restartEpisode(@AuthenticationPrincipal AppUserDetails me, @PathVariable String slug) {
        return stories.restartEpisode(me.getId(), slug);
    }
}
