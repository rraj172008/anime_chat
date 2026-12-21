package com.animechat.controller;

import com.animechat.ai.VoiceCatalog;
import com.animechat.security.AppUserDetails;
import com.animechat.service.VoiceService;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.concurrent.TimeUnit;

@RestController
public class VoiceController {

    private static final MediaType WAV = MediaType.parseMediaType("audio/wav");

    private final VoiceService voice;

    public VoiceController(VoiceService voice) { this.voice = voice; }

    @GetMapping("/api/voice/voices")
    public List<VoiceCatalog.Voice> voices() { return VoiceCatalog.VOICES; }

    @GetMapping("/api/voice/messages/{id}/audio")
    public ResponseEntity<byte[]> audio(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id) {
        return wav(voice.speakMessage(me.getId(), id));
    }

    @GetMapping("/api/admin/voice/preview")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<byte[]> preview(@AuthenticationPrincipal AppUserDetails me,
                                          @RequestParam("voice") String voiceName,
                                          @RequestParam(value = "style", required = false) String style) {
        return wav(voice.preview(me.getId(), voiceName, style));
    }

    private static ResponseEntity<byte[]> wav(byte[] data) {
        return ResponseEntity.ok()
                .contentType(WAV)
                .cacheControl(CacheControl.maxAge(1, TimeUnit.HOURS).cachePrivate())
                .body(data);
    }
}
