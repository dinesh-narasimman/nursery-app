package com.nursury.api_gateway.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nursury.api_gateway.service.JwtService;
import io.jsonwebtoken.Claims;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@Component
public class JwtGlobalFilter implements GlobalFilter, Ordered {

    @Autowired
    private JwtService jwtService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public Mono<Void> filter(
            ServerWebExchange exchange,
            GatewayFilterChain chain) {

        String path = exchange.getRequest()
                .getURI()
                .getPath();

        HttpMethod method = exchange.getRequest().getMethod();

        log.debug("Incoming request: method={}, path={}", method, path);

        if (method == HttpMethod.OPTIONS) {
            log.debug("CORS preflight: path={}", path);
            return chain.filter(exchange);
        }

        // ==========================================
        // PUBLIC APIs
        // ==========================================

        boolean isPublicProductBrowse =
                (method == HttpMethod.GET && path.startsWith("/product/"))
                        || path.equals("/product/getAllProducts"); // POST, but read-only

        boolean isPublicPaymentBrowse = (path.startsWith("/payment/"));

        if (path.equals("/user/login")
                || path.equals("/user/register")
                || path.equals("/payment/webhook")
                || isPublicProductBrowse) {

            log.debug("Public API, no auth required: path={}", path);
            return chain.filter(exchange);
        }

        // ==========================================
        // GET JWT
        // ==========================================

        String authHeader = exchange.getRequest()
                .getHeaders()
                .getFirst(HttpHeaders.AUTHORIZATION);

        if (authHeader == null
                || !authHeader.startsWith("Bearer ")) {

            log.warn("Missing or malformed Authorization header: path={}", path);
            return deny(exchange, HttpStatus.UNAUTHORIZED,
                    "Missing or invalid Authorization header");
        }

        String token = authHeader.substring(7);

        try {

            Claims claims = jwtService.extractAllClaims(token);

            Long userId = claims.get("userId", Long.class);
            String username = claims.getSubject();
            String role = claims.get("role", String.class);

            log.debug("Authenticated request: user={}, role={}, path={}", username, role, path);

            // ======================================
            // PRODUCT ADMIN RULES
            // ======================================

            if (path.startsWith("/product/add") && !"ADMIN".equals(role)) {
                log.warn("Forbidden: user={} attempted admin-only path={}", username, path);
                return deny(exchange, HttpStatus.FORBIDDEN,
                        "Admin role required for this operation");
            }

            if (path.startsWith("/product/update") && !"ADMIN".equals(role)) {
                log.warn("Forbidden: user={} attempted admin-only path={}", username, path);
                return deny(exchange, HttpStatus.FORBIDDEN,
                        "Admin role required for this operation");
            }

            if (path.startsWith("/product/delete") && !"ADMIN".equals(role)) {
                log.warn("Forbidden: user={} attempted admin-only path={}", username, path);
                return deny(exchange, HttpStatus.FORBIDDEN,
                        "Admin role required for this operation");
            }

            // ======================================
            // USER ADMIN RULES
            // ======================================

            if (path.startsWith("/user/delete") && !"ADMIN".equals(role)) {
                log.warn("Forbidden: user={} attempted admin-only path={}", username, path);
                return deny(exchange, HttpStatus.FORBIDDEN,
                        "Admin role required for this operation");
            }

            if (path.startsWith("/user/get") && !"ADMIN".equals(role)) {
                log.warn("Forbidden: user={} attempted admin-only path={}", username, path);
                return deny(exchange, HttpStatus.FORBIDDEN,
                        "Admin role required for this operation");
            }

            if (path.startsWith("/payment/refund") && !"ADMIN".equals(role)) {
                log.warn("Forbidden: user={} attempted admin-only path={}", username, path);
                return deny(exchange, HttpStatus.FORBIDDEN, "Admin role required for this operation");
            }

            if (path.startsWith("/order/confirm")
                    || path.startsWith("/order/cancel")
                    || path.startsWith("/order/internal")
                    || path.startsWith("/cart/clear")) {
                log.warn("Blocked internal endpoint: path={}", path);
                return deny(exchange, HttpStatus.FORBIDDEN, "This endpoint is internal");
            }


            // ======================================
            // PASS USER INFORMATION
            // ======================================

            ServerWebExchange modifiedExchange =
                    exchange.mutate()
                            .request(builder ->
                                    builder.headers(headers -> {
                                        headers.add("X-USER", username);
                                        headers.add("X-ROLE", role);
                                        headers.add("X-USER-ID", userId.toString());
                                    })
                            )
                            .build();

            return chain.filter(modifiedExchange);

        } catch (Exception e) {

            log.warn("JWT validation failed: path={}, reason={}", path, e.getMessage());
            return deny(exchange, HttpStatus.UNAUTHORIZED, "Invalid or expired token");
        }
    }

    private Mono<Void> deny(
            ServerWebExchange exchange,
            HttpStatus status,
            String message) {

        exchange.getResponse().setStatusCode(status);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", status.value());
        body.put("error", status == HttpStatus.UNAUTHORIZED ? "UNAUTHORIZED" : "FORBIDDEN");
        body.put("message", message);
        body.put("path", exchange.getRequest().getURI().getPath());

        try {
            byte[] bytes = objectMapper.writeValueAsBytes(body);
            DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(bytes);
            return exchange.getResponse().writeWith(Mono.just(buffer));
        } catch (Exception e) {
            log.error("Failed to write error response body", e);
            return exchange.getResponse().setComplete();
        }
    }

    @Override
    public int getOrder() {
        return -1;
    }
}