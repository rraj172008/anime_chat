package com.animechat.controller;

import com.animechat.dto.ForgotPasswordRequest;
import com.animechat.dto.ResetPasswordRequest;
import com.animechat.service.PasswordRecoveryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class PasswordRecoveryController {

    private final PasswordRecoveryService recovery;

    public PasswordRecoveryController(PasswordRecoveryService recovery) { this.recovery = recovery; }

    /** Same answer whether or not the email has an account. */
    @PostMapping("/forgot-password")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Map<String, String> forgot(@Valid @RequestBody ForgotPasswordRequest r) {
        recovery.request(r.email());
        return Map.of("message",
                "If an account exists for that email, a reset link is on its way. It works for 30 minutes.");
    }

    @PostMapping("/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reset(@Valid @RequestBody ResetPasswordRequest r) {
        recovery.reset(r.token(), r.password());
    }
}
