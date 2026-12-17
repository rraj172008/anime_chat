package com.animechat.controller;

import com.animechat.dto.ChangePasswordRequest;
import com.animechat.dto.ProfileResponse;
import com.animechat.dto.UpdateProfileRequest;
import com.animechat.entity.User;
import com.animechat.security.AppUserDetails;
import com.animechat.service.ProfileService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/** The signed-in user's own account. The user id always comes from the session, never from the request. */
@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final ProfileService profiles;
    private final SecurityContextRepository ctxRepo;

    public ProfileController(ProfileService profiles, SecurityContextRepository ctxRepo) {
        this.profiles = profiles;
        this.ctxRepo = ctxRepo;
    }

    @GetMapping
    public ProfileResponse get(@AuthenticationPrincipal AppUserDetails me) {
        return ProfileResponse.from(profiles.get(me.getId()));
    }

    @PutMapping
    public ProfileResponse update(@AuthenticationPrincipal AppUserDetails me,
                                  @Valid @RequestBody UpdateProfileRequest r,
                                  HttpServletRequest req, HttpServletResponse res) {
        User u = profiles.update(me.getId(), r);
        refreshSession(u, req, res);
        return ProfileResponse.from(u);
    }

    @PostMapping(value = "/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ProfileResponse uploadAvatar(@AuthenticationPrincipal AppUserDetails me,
                                        @RequestParam("file") MultipartFile file,
                                        HttpServletRequest req, HttpServletResponse res) {
        User u = profiles.setAvatar(me.getId(), file);
        refreshSession(u, req, res);
        return ProfileResponse.from(u);
    }

    @DeleteMapping("/avatar")
    public ProfileResponse removeAvatar(@AuthenticationPrincipal AppUserDetails me,
                                        HttpServletRequest req, HttpServletResponse res) {
        User u = profiles.removeAvatar(me.getId());
        refreshSession(u, req, res);
        return ProfileResponse.from(u);
    }

    @PostMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@AuthenticationPrincipal AppUserDetails me,
                               @Valid @RequestBody ChangePasswordRequest r,
                               HttpServletRequest req, HttpServletResponse res) {
        refreshSession(profiles.changePassword(me.getId(), r), req, res);
    }

    /** Keeps the logged-in session in step with the database (new name, new picture, ...). */
    private void refreshSession(User u, HttpServletRequest req, HttpServletResponse res) {
        AppUserDetails principal = new AppUserDetails(u);
        Authentication auth = UsernamePasswordAuthenticationToken.authenticated(
                principal, null, principal.getAuthorities());
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        ctxRepo.saveContext(context, req, res);
    }
}
