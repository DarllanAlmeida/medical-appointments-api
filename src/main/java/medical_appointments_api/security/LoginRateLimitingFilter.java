package medical_appointments_api.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import medical_appointments_api.exception.ErrorResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * Brute-force protection for /api/auth/login only: caps login attempts per (email, IP) pair to
 * {@code capacity} per rolling {@code window}, using a plain in-memory fixed-window counter (one
 * per key, kept for the process lifetime). That's correct for a single instance; a
 * multi-instance deployment would need a shared store (e.g. Redis) so the limit is enforced
 * across instances.
 * <p>
 * Without eviction, {@code windows} would gain one entry per distinct (IP, email) pair ever seen
 * and never shrink for the life of the process — {@link #evictStaleWindows()} runs periodically
 * to drop entries whose window has already lapsed (safe to drop: the next attempt from that key
 * just starts a fresh window, exactly as if the entry had never been evicted).
 */
@Component
public class LoginRateLimitingFilter extends OncePerRequestFilter {

    private static final String LOGIN_PATH = "/api/auth/login";

    private final ObjectMapper objectMapper;
    private final int capacity;
    private final long windowMillis;
    private final LongSupplier clock;
    private final ConcurrentHashMap<String, RequestWindow> windows = new ConcurrentHashMap<>();

    @Autowired
    public LoginRateLimitingFilter(
            ObjectMapper objectMapper,
            @Value("${security.rate-limit.login.capacity:5}") int capacity,
            @Value("${security.rate-limit.login.window-minutes:1}") long windowMinutes) {
        this(objectMapper, capacity, windowMinutes, System::currentTimeMillis);
    }

    LoginRateLimitingFilter(ObjectMapper objectMapper, int capacity, long windowMinutes, LongSupplier clock) {
        this.objectMapper = objectMapper;
        this.capacity = capacity;
        this.windowMillis = windowMinutes * 60_000L;
        this.clock = clock;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        if (!HttpMethod.POST.matches(request.getMethod()) || !LOGIN_PATH.equals(request.getRequestURI())) {
            filterChain.doFilter(request, response);
            return;
        }

        CachedBodyHttpServletRequest cachedRequest = new CachedBodyHttpServletRequest(request);
        String key = request.getRemoteAddr() + "|" + extractEmail(cachedRequest.getCachedBodyAsString());

        if (tryConsume(key)) {
            filterChain.doFilter(cachedRequest, response);
            return;
        }

        response.setStatus(429);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        ErrorResponse errorResponse = new ErrorResponse(429, "Too many login attempts. Please try again later.");
        response.getWriter().write(objectMapper.writeValueAsString(errorResponse));
    }

    boolean tryConsume(String key) {
        long now = clock.getAsLong();
        RequestWindow window = windows.computeIfAbsent(key, ignored -> new RequestWindow(now));

        synchronized (window) {
            if (now - window.startMillis >= windowMillis) {
                window.startMillis = now;
                window.count = 0;
            }

            if (window.count < capacity) {
                window.count++;
                return true;
            }

            return false;
        }
    }

    /**
     * Drops any window whose current period has already fully lapsed. Runs on a fixed schedule
     * (security.rate-limit.login.cleanup-interval-ms, default 5 minutes) rather than on every
     * request, since sweeping the whole map is O(n) and doesn't need to happen that often.
     */
    @Scheduled(fixedRateString = "${security.rate-limit.login.cleanup-interval-ms:300000}")
    void evictStaleWindows() {
        long now = clock.getAsLong();
        windows.entrySet().removeIf(entry -> {
            RequestWindow window = entry.getValue();
            synchronized (window) {
                return now - window.startMillis >= windowMillis;
            }
        });
    }

    int trackedKeyCount() {
        return windows.size();
    }

    private String extractEmail(String body) {
        try {
            String email = objectMapper.readTree(body).path("email").asString("");
            return email == null || email.isBlank() ? "unknown" : email.trim().toLowerCase(Locale.ROOT);
        } catch (Exception e) {
            return "unknown";
        }
    }

    private static final class RequestWindow {
        private long startMillis;
        private int count;

        private RequestWindow(long startMillis) {
            this.startMillis = startMillis;
        }
    }
}
