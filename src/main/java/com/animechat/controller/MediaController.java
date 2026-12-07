package com.animechat.controller;

import com.animechat.service.ImageService;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Path;
import java.time.Duration;

@RestController
public class MediaController {

    private final ImageService images;

    public MediaController(ImageService images) { this.images = images; }

    @GetMapping("/media/characters/{filename:.+}")
    public ResponseEntity<Resource> character(@PathVariable String filename) {
        Path file = images.resolve(filename);
        if (file == null) return ResponseEntity.notFound().build();

        MediaType type = filename.endsWith(".png") ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG;
        return ResponseEntity.ok()
                .contentType(type)
                .cacheControl(CacheControl.maxAge(Duration.ofDays(7)).cachePublic())
                .body(new FileSystemResource(file));
    }
}