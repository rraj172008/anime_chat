package com.animechat.controller;

import com.animechat.dto.MemoryDto;
import com.animechat.security.AppUserDetails;
import com.animechat.service.MemoryService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** All operations are scoped to the signed-in user; ids from the URL are never trusted on their own. */
@RestController
public class MemoryController {

    private final MemoryService memories;

    public MemoryController(MemoryService memories) { this.memories = memories; }

    @GetMapping("/api/characters/{characterId}/memories")
    public List<MemoryDto> list(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long characterId) {
        return memories.list(me.getId(), characterId);
    }

    @DeleteMapping("/api/memories/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id) {
        memories.delete(me.getId(), id);
    }

    @DeleteMapping("/api/characters/{characterId}/memories")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAll(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long characterId) {
        memories.deleteAll(me.getId(), characterId);
    }
}