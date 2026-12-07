package com.animechat.ratelimit;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;

/** Per-IP limits on login, admin login and registration. Runs before CSRF and authentication. */
public class AuthRateLimitFilter extends OncePerRequestFilter {

    private static final String LOGIN = "/api/auth/login";
    private static final String ADMIN_LOGIN = "/api/auth/admin-login";
    private static final String REGISTER = "/api/auth/register";

    private final RateLimiter limiter;
    private final int loginPerMinute;
    private final int registerPerHour;

    public AuthRateLimitFilter(RateLimiter limiter, int loginPerMinute, int registerPerHour) {
        this.limiter = limiter;
        this.loginPerMinute = loginPerMinute;
        this.registerPerHour = registerPerHour;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest req) {
        if (!"POST".equals(req.getMethod())) return true;
        String p = req.getRequestURI();
        return !(p.equals(LOGIN) || p.equals(ADMIN_LOGIN) || p.equals(REGISTER));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        // getRemoteAddr() is the socket address, or the real client IP when forwarded headers are
        // enabled for a trusted proxy. X-Forwarded-For is never read here, because clients can forge it.
        String ip = req.getRemoteAddr();
        RateLimiter.Result r = req.getRequestURI().equals(REGISTER)
                ? limiter.tryAcquire("register:" + ip, registerPerHour, Duration.ofHours(1))
                : limiter.tryAcquire("login:" + ip, loginPerMinute, Duration.ofMinutes(1));

        if (r.allowed()) {
            chain.doFilter(req, res);
            return;
        }
        res.setStatus(429);
        res.setHeader("Retry-After", String.valueOf(r.retryAfterSeconds()));
        res.setContentType("application/json");
        res.getWriter().write("{\"error\":\"Too many attempts. Please wait a moment and try again.\"}");
    }
}