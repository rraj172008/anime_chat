package com.animechat.controller;

import com.animechat.dto.StatsResponse;
import com.animechat.service.StatsService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/stats")
@PreAuthorize("hasRole('ADMIN')")
public class AdminStatsController {

    private final StatsService stats;

    public AdminStatsController(StatsService stats) { this.stats = stats; }

    @GetMapping
    public StatsResponse get() { return stats.load(); }
}