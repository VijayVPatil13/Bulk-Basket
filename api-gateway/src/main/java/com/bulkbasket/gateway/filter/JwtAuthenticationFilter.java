package com.bulkbasket.gateway.filter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Set;

@Component
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

    @Value("${jwt.secret}")
    private String jwtSecret;

    private static final Set<String> ALLOWED_ORIGINS = Set.of(
            "http://localhost:5173",
            "http://127.0.0.1:5173",
            "http://localhost:5174",
            "http://127.0.0.1:5174",
            "http://localhost:3000"
    );

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();
        HttpMethod method = request.getMethod();

        // 1. Allow preflight OPTIONS requests
        if (HttpMethod.OPTIONS.equals(method)) {
            return chain.filter(exchange);
        }

        // 2. Allow public paths without JWT verification
        if (isPublicPath(path)) {
            return chain.filter(exchange);
        }

        // 3. Check for Bearer token
        String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return onError(exchange, HttpStatus.UNAUTHORIZED, "Missing or invalid Authorization header");
        }

        String token = authHeader.substring(7);
        Claims claims;
        try {
            SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
            claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (Exception e) {
            return onError(exchange, HttpStatus.UNAUTHORIZED, "Invalid or expired JWT token: " + e.getMessage());
        }

        String role = claims.get("role", String.class);
        Object userIdObj = claims.get("userId");
        String userId = userIdObj != null ? String.valueOf(userIdObj) : "";
        String email = claims.getSubject();
        String fullName = claims.get("fullName", String.class);

        // 4. Role-based Route Protection
        if (!isAuthorized(path, method, role)) {
            return onError(exchange, HttpStatus.FORBIDDEN, "Access denied: Role " + role + " is not authorized for " + method + " " + path);
        }

        // 5. Forward user info headers downstream
        ServerHttpRequest mutatedRequest = request.mutate()
                .header("X-User-Id", userId)
                .header("X-User-Email", email != null ? email : "")
                .header("X-User-Role", role != null ? role : "")
                .header("X-User-Name", fullName != null ? fullName : "")
                .build();

        return chain.filter(exchange.mutate().request(mutatedRequest).build());
    }

    private boolean isPublicPath(String path) {
        if (path == null) return false;
        return path.startsWith("/api/auth/") ||
               path.equals("/api/auth") ||
               path.startsWith("/actuator/") ||
               path.startsWith("/eureka/");
    }

    private boolean isAuthorized(String path, HttpMethod method, String role) {
        if (role == null) return false;

        // Admin-only endpoints
        if (path.matches("^/api/windows/\\d+/aggregate$") ||
            path.matches("^/api/negotiations/\\d+/admin-finalize$") ||
            (HttpMethod.POST.equals(method) && path.equals("/api/windows")) ||
            (HttpMethod.POST.equals(method) && path.equals("/api/catalog"))) {
            return "ADMIN".equalsIgnoreCase(role);
        }

        // Vendor-only endpoints
        if (path.matches("^/api/negotiations/\\d+/quote$") ||
            path.matches("^/api/negotiations/\\d+/respond$") ||
            path.matches("^/api/fulfillment/\\d+/delivery-status$")) {
            return "VENDOR".equalsIgnoreCase(role);
        }

        // Resident-only write endpoints
        if (path.startsWith("/api/orders/basket") && (HttpMethod.POST.equals(method) || HttpMethod.DELETE.equals(method))) {
            return "RESIDENT".equalsIgnoreCase(role);
        }
        if (path.matches("^/api/payments/\\d+/pay$")) {
            return "RESIDENT".equalsIgnoreCase(role);
        }

        // All other read/shared endpoints allowed for authenticated users
        return true;
    }

    private Mono<Void> onError(ServerWebExchange exchange, HttpStatus status, String err) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        String origin = exchange.getRequest().getHeaders().getFirst(HttpHeaders.ORIGIN);
        if (origin != null && ALLOWED_ORIGINS.contains(origin)) {
            response.getHeaders().set(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, origin);
            response.getHeaders().set(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS, "true");
            response.getHeaders().set(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS, "Authorization, Content-Type, Accept, Origin, X-Requested-With");
            response.getHeaders().set(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS, "GET, POST, PUT, PATCH, DELETE, OPTIONS");
        }

        String body = String.format("{\"error\": \"%s\", \"status\": %d}", err, status.value());
        DataBuffer buffer = response.bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        return -100; // Run early in filter chain
    }
}
