package cl.biorsur.common.web;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Limite simple de peticiones por IP (240 por minuto por defecto),
 * equivalente al rate limiter del backend Node.
 */
@Component
@Order(3)
public class RateLimitFilter extends OncePerRequestFilter {

    private record Window(int count, long resetAt) {
    }

    private final Map<String, Window> hits = new ConcurrentHashMap<>();
    private final int max;
    private final long windowMs;
    private final ObjectMapper objectMapper;

    public RateLimitFilter(
            @Value("${app.rate-limit.max:240}") int max,
            @Value("${app.rate-limit.window-ms:60000}") long windowMs,
            ObjectMapper objectMapper) {
        this.max = max;
        this.windowMs = windowMs;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return "OPTIONS".equalsIgnoreCase(request.getMethod())
                || "/salud".equals(path)
                || path.startsWith("/h2-console");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String key = request.getRemoteAddr() == null ? "desconocido" : request.getRemoteAddr();
        long now = System.currentTimeMillis();

        Window window = hits.compute(key, (ip, current) -> {
            if (current == null || current.resetAt() <= now) {
                return new Window(1, now + windowMs);
            }
            return new Window(current.count() + 1, current.resetAt());
        });

        if (window.count() > max) {
            response.setStatus(429);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding("UTF-8");
            objectMapper.writeValue(response.getWriter(),
                    Map.of("error", "Demasiadas peticiones, intente mas tarde"));
            return;
        }

        filterChain.doFilter(request, response);
    }
}
