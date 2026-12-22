package com.example.carshop.security;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Stops guessing the administrator's password: after 5 failed logins from one address the next ones
 * get 429, without checking the password, until 15 minutes pass from the last failed one. Kept in
 * memory, so a restart of the application forgets it.
 */
class LoginLimitFilter extends OncePerRequestFilter {

  private static final int MAX_FAILED = 5;
  private static final Duration BREAK = Duration.ofMinutes(15);

  private record Attempts(int count, Instant until) {
  }

  private final RequestMatcher login = PathPatternRequestMatcher.pathPattern(HttpMethod.POST,
      "/auth/login");
  private final Map<String, Attempts> attempts = new ConcurrentHashMap<>();

  @Override
  protected boolean shouldNotFilter(HttpServletRequest request) {
    return !login.matches(request);
  }

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
      FilterChain filterChain) throws ServletException, IOException {
    Instant now = Instant.now();
    attempts.values().removeIf(old -> !old.until().isAfter(now));

    // counted before the password is checked: many at once do not slip through
    String address = request.getRemoteAddr();
    Attempts current = attempts.merge(address, new Attempts(1, now.plus(BREAK)),
        (old, first) -> old.count() > MAX_FAILED ? old
            : new Attempts(old.count() + 1,
                old.count() == MAX_FAILED ? old.until() : first.until()));
    if (current.count() > MAX_FAILED) {
      response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
      response.setHeader(HttpHeaders.RETRY_AFTER,
          String.valueOf(Duration.between(now, current.until()).toSeconds()));
      return;
    }

    filterChain.doFilter(request, response);
    if (response.getStatus() == HttpStatus.NO_CONTENT.value()) {
      attempts.remove(address);
    }
  }
}
