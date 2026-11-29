package com.gridpulse.gateway;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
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

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

/**
 * Central JWT enforcement for every client request:
 *  - public endpoints: login, register, health
 *  - everything else needs a valid, non-expired Bearer token
 *  - write operations on meters/alerts and all /auth/users endpoints need ROLE ADMIN
 * Validated identity is forwarded to services as X-User-Name / X-User-Id / X-User-Role.
 */
@Component
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

    private static final List<String> PUBLIC_PATHS = List.of("/auth/login", "/auth/register", "/actuator/health");

    private final JwtUtil jwtUtil;

    public JwtAuthenticationFilter(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        if (HttpMethod.OPTIONS.equals(request.getMethod()) || PUBLIC_PATHS.contains(path)) {
            return chain.filter(exchange);
        }

        String header = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith("Bearer ")) {
            return error(exchange, HttpStatus.UNAUTHORIZED, "Missing or malformed Authorization header");
        }

        Claims claims;
        try {
            claims = jwtUtil.parse(header.substring(7));
        } catch (ExpiredJwtException e) {
            return error(exchange, HttpStatus.UNAUTHORIZED, "Token expired");
        } catch (JwtException | IllegalArgumentException e) {
            return error(exchange, HttpStatus.UNAUTHORIZED, "Invalid token");
        }

        String role = claims.get("role", String.class);
        if (!isAllowed(request.getMethod(), path, role)) {
            return error(exchange, HttpStatus.FORBIDDEN, "Role " + role + " is not allowed to access " + path);
        }

        Object uid = claims.get("uid");
        ServerHttpRequest mutated = request.mutate().headers(h -> {
            h.remove("X-User-Name");
            h.remove("X-User-Id");
            h.remove("X-User-Role");
            h.set("X-User-Name", claims.getSubject());
            h.set("X-User-Id", uid == null ? "" : String.valueOf(((Number) uid).longValue()));
            h.set("X-User-Role", role == null ? "" : role);
        }).build();
        return chain.filter(exchange.mutate().request(mutated).build());
    }

    boolean isAllowed(HttpMethod method, String path, String role) {
        boolean admin = "ADMIN".equals(role);
        if (path.startsWith("/auth/users")) {
            return admin;
        }
        if (path.startsWith("/api/meters") || path.startsWith("/api/alerts")) {
            return HttpMethod.GET.equals(method) || admin;
        }
        return true; // /api/usage and /auth/validate: any authenticated user
    }

    private Mono<Void> error(ServerWebExchange exchange, HttpStatus status, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"timestamp\":\"" + Instant.now() + "\",\"status\":" + status.value()
                + ",\"error\":\"" + status.getReasonPhrase() + "\",\"message\":\"" + message.replace("\"", "'") + "\"}";
        DataBuffer buffer = response.bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        return -1;
    }
}
