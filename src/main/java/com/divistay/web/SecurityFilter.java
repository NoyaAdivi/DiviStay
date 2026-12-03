package com.divistay.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Security headers on every response, and a small in-memory rate limit on form posts
 * (creating groups, paying, reminders) so a script can't flood the site.
 * Normal use never comes close to the limit.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class SecurityFilter extends OncePerRequestFilter {

    static final int MAX_POSTS = 30;
    private static final long WINDOW_MS = 60_000;

    private record Window(long start, int count) {
    }

    private final Map<String, Window> posts = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("X-Frame-Options", "SAMEORIGIN");
        response.setHeader("Referrer-Policy", "strict-origin-when-cross-origin");
        response.setHeader("Permissions-Policy", "camera=(), microphone=(), geolocation=()");
        response.setHeader("Content-Security-Policy", "frame-ancestors 'self'; base-uri 'self'; object-src 'none'");
        if ("https".equalsIgnoreCase(request.getHeader("X-Forwarded-Proto")) || request.isSecure()) {
            response.setHeader("Strict-Transport-Security", "max-age=31536000; includeSubDomains");
        }

        if ("POST".equalsIgnoreCase(request.getMethod()) && !allow(clientIp(request))) {
            response.setStatus(429);
            response.setHeader("Retry-After", "60");
            response.setContentType("text/html; charset=UTF-8");
            response.getOutputStream().write(("<!doctype html><meta charset=\"utf-8\"><title>DiviStay</title>"
                    + "<p style=\"font-family:sans-serif;text-align:center;margin-top:3em\">"
                    + "Too many requests. Please wait a minute and try again.<br>"
                    + "<span dir=\"rtl\">יותר מדי בקשות. חכו דקה ונסו שוב.</span></p>").getBytes(StandardCharsets.UTF_8));
            return;
        }
        chain.doFilter(request, response);
    }

    boolean allow(String ip) {
        long now = System.currentTimeMillis();
        if (posts.size() > 10_000) {
            posts.clear();
        }
        Window w = posts.compute(ip, (k, old) ->
                old == null || now - old.start() > WINDOW_MS ? new Window(now, 1) : new Window(old.start(), old.count() + 1));
        return w.count() <= MAX_POSTS;
    }

    private static String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
