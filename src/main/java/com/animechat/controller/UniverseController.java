package com.animechat.controller;

import com.animechat.dto.UniverseDtos.Dashboard;
import com.animechat.security.AppUserDetails;
import com.animechat.service.UniverseService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class UniverseController {

    private final UniverseService universe;

    public UniverseController(UniverseService universe) { this.universe = universe; }

    @GetMapping("/api/universe")
    public Dashboard me(@AuthenticationPrincipal AppUserDetails me) { return universe.load(me); }
}
