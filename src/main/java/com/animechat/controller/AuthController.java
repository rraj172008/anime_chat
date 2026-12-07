package com.animechat.controller;

import com.animechat.dto.*;
import com.animechat.entity.Role;
import com.animechat.security.AppUserDetails;
import com.animechat.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final AuthenticationManager authManager;
    private final SecurityContextRepository ctxRepo;

    public AuthController(AuthService authService, AuthenticationManager authManager,
                          SecurityContextRepository ctxRepo) {
        this.authService = authService;
        this.authManager = authManager;
        this.ctxRepo = ctxRepo;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest r,
                                 HttpServletRequest req, HttpServletResponse res) {
        authService.register(r);
        return startSession(r.email(), r.password(), false, req, res);
    }

    @PostMapping("/login")
    public UserResponse login(@Valid @RequestBody LoginRequest r,
                              HttpServletRequest req, HttpServletResponse res) {
        return startSession(r.email(), r.password(), false, req, res);
    }

    /** Used only by the admin login page; rejects non-admin accounts with the same generic error. */
    @PostMapping("/admin-login")
    public UserResponse adminLogin(@Valid @RequestBody LoginRequest r,
                                   HttpServletRequest req, HttpServletResponse res) {
        return startSession(r.email(), r.password(), true, req, res);
    }

    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal AppUserDetails user) {
        return UserResponse.from(user);
    }

    private UserResponse startSession(String email, String password, boolean adminOnly,
                                      HttpServletRequest req, HttpServletResponse res) {
        Authentication auth;
        try {
            auth = authManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(email.trim().toLowerCase(), password));
        } catch (AuthenticationException e) {
            throw new BadCredentialsException("Invalid email or password");
        }

        AppUserDetails principal = (AppUserDetails) auth.getPrincipal();
        if (adminOnly && principal.getRole() != Role.ADMIN) {
            throw new BadCredentialsException("Invalid email or password");
        }

        // New session id on login prevents session fixation.
        req.getSession(true);
        req.changeSessionId();

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        ctxRepo.saveContext(context, req, res);

        return UserResponse.from(principal);
    }
}