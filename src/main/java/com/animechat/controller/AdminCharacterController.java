package com.animechat.controller;

import com.animechat.dto.AdminCharacterResponse;
import com.animechat.dto.CharacterRequest;
import com.animechat.service.CharacterService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/admin/characters")
@PreAuthorize("hasRole('ADMIN')")
public class AdminCharacterController {

    private final CharacterService characters;

    public AdminCharacterController(CharacterService characters) { this.characters = characters; }

    @GetMapping
    public List<AdminCharacterResponse> list() { return characters.listAll(); }

    @GetMapping("/{id}")
    public AdminCharacterResponse get(@PathVariable Long id) { return characters.getAdmin(id); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AdminCharacterResponse create(@Valid @RequestBody CharacterRequest r) { return characters.create(r); }

    @PutMapping("/{id}")
    public AdminCharacterResponse update(@PathVariable Long id, @Valid @RequestBody CharacterRequest r) {
        return characters.update(id, r);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) { characters.delete(id); }

    @PostMapping(value = "/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public AdminCharacterResponse uploadImage(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        return characters.setImage(id, file);
    }

    @DeleteMapping("/{id}/image")
    public AdminCharacterResponse removeImage(@PathVariable Long id) { return characters.clearImage(id); }
}