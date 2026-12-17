package com.animechat.service;

import com.animechat.dto.ChangePasswordRequest;
import com.animechat.dto.UpdateProfileRequest;
import com.animechat.entity.User;
import com.animechat.exception.ApiException;
import com.animechat.exception.RateLimitException;
import com.animechat.ratelimit.RateLimiter;
import com.animechat.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.time.LocalDate;
import java.util.Locale;

/** Everything a signed-in user can change about their own account. Always scoped to the caller's id. */
@Service
public class ProfileService {

    private static final LocalDate EARLIEST_BIRTH_DATE = LocalDate.of(1900, 1, 1);

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final ImageService images;
    private final RateLimiter limiter;

    public ProfileService(UserRepository users, PasswordEncoder encoder, ImageService images, RateLimiter limiter) {
        this.users = users;
        this.encoder = encoder;
        this.images = images;
        this.limiter = limiter;
    }

    @Transactional(readOnly = true)
    public User get(Long userId) {
        return find(userId);
    }

    /** Updates username, email, date of birth and phone. Changing the email needs the current password. */
    @Transactional
    public User update(Long userId, UpdateProfileRequest r) {
        User u = find(userId);

        String username = r.username().trim();
        String email = r.email().trim().toLowerCase(Locale.ROOT);
        String phone = (r.phone() == null || r.phone().isBlank()) ? null : r.phone().trim();
        LocalDate dob = r.dateOfBirth();

        if (dob != null && dob.isBefore(EARLIEST_BIRTH_DATE)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Enter a valid date of birth");
        }

        boolean emailChanged = !email.equals(u.getEmail());
        if (emailChanged) requirePassword(u, r.currentPassword());

        if (!username.equals(u.getUsername()) && users.existsByUsernameAndIdNot(username, userId)) {
            throw new ApiException(HttpStatus.CONFLICT, "That username is already taken");
        }
        if (emailChanged && users.existsByEmailAndIdNot(email, userId)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with that email already exists");
        }

        u.setUsername(username);
        u.setEmail(email);
        u.setDateOfBirth(dob);
        u.setPhone(phone);
        try {
            return users.saveAndFlush(u);
        } catch (DataIntegrityViolationException e) {            // race with another signup or edit
            throw new ApiException(HttpStatus.CONFLICT, "Username or email is already in use");
        }
    }

    @Transactional
    public User changePassword(Long userId, ChangePasswordRequest r) {
        User u = find(userId);
        requirePassword(u, r.currentPassword());
        if (encoder.matches(r.newPassword(), u.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Choose a password you have not used just now");
        }
        u.setPasswordHash(encoder.encode(r.newPassword()));
        return users.saveAndFlush(u);
    }

    /** Not transactional on purpose: the upload to Cloudinary should not hold a database transaction open. */
    public User setAvatar(Long userId, MultipartFile file) {
        User u = find(userId);
        String newUrl = images.store(file, ImageService.AVATAR_FOLDER);
        String oldUrl = u.getAvatarUrl();
        u.setAvatarUrl(newUrl);
        User saved;
        try {
            saved = users.saveAndFlush(u);
        } catch (RuntimeException e) {
            images.delete(newUrl);
            throw e;
        }
        images.delete(oldUrl);
        return saved;
    }

    public User removeAvatar(Long userId) {
        User u = find(userId);
        String oldUrl = u.getAvatarUrl();
        u.setAvatarUrl(null);
        User saved = users.saveAndFlush(u);
        images.delete(oldUrl);
        return saved;
    }

    // ---- helpers ----

    private User find(Long userId) {
        return users.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Account not found"));
    }

    /** Guards actions that need proof of the password, and slows down guessing from a stolen session. */
    private void requirePassword(User u, String given) {
        RateLimiter.Result r = limiter.tryAcquire("pw:" + u.getId(), 6, Duration.ofMinutes(15));
        if (!r.allowed()) {
            throw new RateLimitException("Too many attempts. Please wait a few minutes and try again.",
                    r.retryAfterSeconds());
        }
        if (given == null || given.isBlank() || !encoder.matches(given, u.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Current password is incorrect");
        }
    }
}
