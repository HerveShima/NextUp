package edu.augustana.nextup.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Map;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Dev-scale in-memory OTP store. Fine for a single-instance deployment;
 * move to a shared cache (e.g. Redis) before running more than one backend instance.
 */
@Service
public class OtpService {

    private final Map<String, OtpEntry> otpsByEmail = new ConcurrentHashMap<>();
    private final Map<String, List<Instant>> requestsByEmail = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    private static final int MAX_REQUESTS_PER_WINDOW = 3;
    private static final int MAX_VERIFY_ATTEMPTS = 5;
    private static final long REQUEST_WINDOW_MINUTES = 15;
    private static final int MAX_TRACKED_EMAILS = 10_000;

    @Value("${nextup.otp.expiration-minutes:10}")
    private long expirationMinutes = 10;

    @Value("${nextup.allowed-email-domain:augustana.edu}")
    private String allowedDomain = "augustana.edu";

    public boolean isAllowedEmail(String email) {
        return email != null && email.trim().toLowerCase(Locale.ROOT).endsWith("@" + allowedDomain.toLowerCase(Locale.ROOT));
    }

    public String generateAndStoreOtp(String email) {
        String normalizedEmail = normalize(email);
        enforceRequestLimit(normalizedEmail);
        String code = String.format(Locale.ROOT, "%06d", random.nextInt(1_000_000));
        Instant expiresAt = Instant.now().plusSeconds(expirationMinutes * 60);
        otpsByEmail.put(normalizedEmail, new OtpEntry(code, expiresAt, 0));
        return code;
    }

    /** Verifies and consumes the code atomically; five incorrect attempts invalidate it. */
    public boolean consumeIfValid(String email, String code) {
        String normalizedEmail = normalize(email);
        boolean[] consumed = {false};
        otpsByEmail.computeIfPresent(normalizedEmail, (key, entry) -> {
            if (!Instant.now().isBefore(entry.expiresAt())) {
                return null;
            }
            if (entry.code().equals(code)) {
                consumed[0] = true;
                return null;
            }
            int failedAttempts = entry.failedAttempts() + 1;
            return failedAttempts >= MAX_VERIFY_ATTEMPTS
                    ? null : new OtpEntry(entry.code(), entry.expiresAt(), failedAttempts);
        });
        return consumed[0];
    }

    private void enforceRequestLimit(String email) {
        Instant now = Instant.now();
        Instant windowStart = now.minusSeconds(REQUEST_WINDOW_MINUTES * 60);
        if (!requestsByEmail.containsKey(email) && requestsByEmail.size() >= MAX_TRACKED_EMAILS) {
            requestsByEmail.forEach((key, ignored) -> requestsByEmail.computeIfPresent(key, (currentKey, recent) ->
                    recent.isEmpty() || recent.get(recent.size() - 1).isBefore(windowStart) ? null : recent));
            if (requestsByEmail.size() >= MAX_TRACKED_EMAILS) {
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                        "Sign-in requests are temporarily busy. Please try again shortly.");
            }
        }
        boolean[] limited = {false};
        requestsByEmail.compute(email, (key, recentRequests) -> {
            List<Instant> requests = recentRequests == null ? new ArrayList<>() : new ArrayList<>(recentRequests);
            requests.removeIf(requestedAt -> requestedAt.isBefore(windowStart));
            if (requests.size() >= MAX_REQUESTS_PER_WINDOW) {
                limited[0] = true;
            } else {
                requests.add(now);
            }
            return List.copyOf(requests);
        });
        if (limited[0]) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many sign-in codes requested. Wait 15 minutes before trying again.");
        }
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private record OtpEntry(String code, Instant expiresAt, int failedAttempts) {}
}
