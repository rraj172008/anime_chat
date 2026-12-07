package com.animechat.controller;

import com.animechat.dto.CharacterDetail;
import com.animechat.dto.CharacterSummary;
import com.animechat.service.CharacterService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/characters")
public class CharacterController {

    private final CharacterService characters;

    public CharacterController(CharacterService characters) { this.characters = characters; }

    @GetMapping
    public List<CharacterSummary> list(@RequestParam(name = "q", required = false) String q) {
        return characters.search(q);
    }

    @GetMapping("/{id}")
    public CharacterDetail get(@PathVariable Long id) {
        return characters.getPublic(id);
    }
}