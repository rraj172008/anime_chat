package com.animechat.service;

import com.animechat.dto.RegisterRequest;
import com.animechat.entity.Role;
import com.animechat.entity.User;
import com.animechat.exception.ApiException;
import com.animechat.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder encoder;

    public AuthService(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @Transactional
    public User register(RegisterRequest r) {
        String username = r.username().trim();
        String email = r.email().trim().toLowerCase();

        if (users.existsByUsername(username))
            throw new ApiException(HttpStatus.CONFLICT, "That username is already taken");
        if (users.existsByEmail(email))
            throw new ApiException(HttpStatus.CONFLICT, "An account with that email already exists");

        try {
            // New accounts are ALWAYS role USER. Role is never read from the request.
            return users.saveAndFlush(new User(username, email, encoder.encode(r.password()), Role.USER));
        } catch (DataIntegrityViolationException e) {   // race between two simultaneous signups
            throw new ApiException(HttpStatus.CONFLICT, "Username or email is already in use");
        }
    }
}