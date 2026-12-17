package com.animechat.config;
import com.animechat.ratelimit.AuthRateLimitFilter;
import com.animechat.ratelimit.RateLimiter;
import org.springframework.beans.factory.annotation.Value;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.*;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;

import java.io.IOException;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(12); }

    @Bean
    AuthenticationManager authenticationManager(AuthenticationConfiguration c) throws Exception {
        return c.getAuthenticationManager();
    }

    @Bean
    SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
       SecurityFilterChain filterChain(HttpSecurity http, SecurityContextRepository ctxRepo,
                                    RateLimiter rateLimiter,
                                    @Value("${app.limits.login-per-minute:10}") int loginPerMinute,
                                    @Value("${app.limits.register-per-hour:5}") int registerPerHour,
                                    @Value("${app.limits.recovery-per-hour:10}") int recoveryPerHour) throws Exception {
        AuthenticationEntryPoint entryPoint = (req, res, ex) -> {
            String uri = req.getRequestURI();
            if (uri.startsWith("/api/")) {
                json(res, 401, "Authentication required");
            } else if (uri.startsWith("/admin/")) {
                res.sendRedirect("/admin/login.html");
            } else {
                res.sendRedirect("/login.html");
            }
        };

        AccessDeniedHandler denied = (req, res, ex) -> {
            if (req.getRequestURI().startsWith("/api/")) json(res, 403, "Forbidden");
            else res.sendError(403);
        };

        http
            .csrf(csrf -> csrf
                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
            .addFilterAfter(new CsrfCookieFilter(), BasicAuthenticationFilter.class)
                        .addFilterBefore(new AuthRateLimitFilter(rateLimiter, loginPerMinute, registerPerHour, recoveryPerHour), CsrfFilter.class)
            .securityContext(sc -> sc.securityContextRepository(ctxRepo))
            .authorizeHttpRequests(a -> a
                .requestMatchers("/", "/index.html", "/login.html", "/register.html", "/privacy.html",
                                 "/forgot-password.html", "/reset-password.html",
                                 "/admin/login.html", "/css/**", "/js/**", "/img/**", "/fonts/**",
                                 "/video/**", "/audio/**", "/favicon.ico", "/error").permitAll()
                .requestMatchers(HttpMethod.POST,
                                 "/api/auth/register", "/api/auth/login", "/api/auth/admin-login",
                                 "/api/auth/forgot-password", "/api/auth/reset-password").permitAll()
                .requestMatchers("/api/admin/**", "/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated())
            .exceptionHandling(e -> e.authenticationEntryPoint(entryPoint).accessDeniedHandler(denied))
            .logout(l -> l
                .logoutUrl("/api/auth/logout")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .logoutSuccessHandler((req, res, auth) -> res.setStatus(204)))
            .headers(h -> h
                .contentSecurityPolicy(csp -> csp.policyDirectives(
                    "default-src 'self'; script-src 'self'; " +
                    "style-src 'self' https://fonts.googleapis.com; " +
                    "font-src 'self' data: https://fonts.gstatic.com; " +
                    "img-src 'self' data: https://res.cloudinary.com; media-src 'self'; " +
                    "frame-ancestors 'none'; base-uri 'self'; form-action 'self'"))
                                .frameOptions(f -> f.deny())
                .referrerPolicy(r -> r.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.SAME_ORIGIN)));

        return http.build();
    }

    private static void json(HttpServletResponse res, int status, String msg) throws IOException {
        res.setStatus(status);
        res.setContentType("application/json");
        res.getWriter().write("{\"error\":\"" + msg + "\"}");
    }

    /** Forces the deferred CSRF token to load so the XSRF-TOKEN cookie is set on every response. */
    static final class CsrfCookieFilter extends OncePerRequestFilter {
        @Override
        protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
                throws ServletException, IOException {
            CsrfToken token = (CsrfToken) req.getAttribute(CsrfToken.class.getName());
            if (token != null) token.getToken();
            chain.doFilter(req, res);
        }
    }
}