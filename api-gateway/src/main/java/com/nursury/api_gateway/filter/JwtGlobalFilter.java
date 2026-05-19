package com.nursury.api_gateway.filter;

import com.nursury.api_gateway.service.JwtService;
import io.jsonwebtoken.Claims;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
public class JwtGlobalFilter implements GlobalFilter, Ordered {

    @Autowired
    private JwtService jwtService;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange,
                             GatewayFilterChain chain) {

        String path = exchange.getRequest()
                .getURI()
                .getPath();

        System.out.println("PATH = " + path);

        // PUBLIC APIS
        if (path.equals("/user/login") ||
                path.equals("/user/register")) {

            return chain.filter(exchange);
        }

        String authHeader = exchange.getRequest()
                .getHeaders()
                .getFirst(HttpHeaders.AUTHORIZATION);

        if (authHeader == null ||
                !authHeader.startsWith("Bearer ")) {

            return deny(exchange, HttpStatus.UNAUTHORIZED);
        }

        String token = authHeader.substring(7);

        try {

            Claims claims =
                    jwtService.extractAllClaims(token);
            Long userId = claims.get("userId", Long.class);
            String username = claims.getSubject();
            String role = claims.get("role", String.class);

            System.out.println("USER = " + username);
            System.out.println("ROLE = " + role);

            //  USER SERVICE ADMIN RULES ONLY

            // PRODUCT SERVICE ADMIN RULES

            if (path.startsWith("/product/add")
                    && !"ADMIN".equals(role)) {

                return deny(exchange, HttpStatus.FORBIDDEN);
            }

            if (path.startsWith("/product/update")
                    && !"ADMIN".equals(role)) {

                return deny(exchange, HttpStatus.FORBIDDEN);
            }

            if (path.startsWith("/product/delete")
                    && !"ADMIN".equals(role)) {

                return deny(exchange, HttpStatus.FORBIDDEN);
            }
            if (path.startsWith("/user/delete")
                    && !"ADMIN".equals(role)) {

                return deny(exchange, HttpStatus.FORBIDDEN);
            }

            if (path.startsWith("/user/get")
                    && !"ADMIN".equals(role)) {

                return deny(exchange, HttpStatus.FORBIDDEN);
            }

            // PASS USER INFO TO MICROSERVICES
            ServerWebExchange modifiedExchange =
                    exchange.mutate()
                            .request(builder ->
                                    builder.headers(headers -> {

                                        headers.add("X-USER", username);
                                        headers.add("X-ROLE", role);
                                        headers.add("X-USER-ID", userId.toString());
                                    }))
                            .build();

            return chain.filter(modifiedExchange);

        }
        catch (Exception e) {

            e.printStackTrace();

            return deny(exchange,
                    HttpStatus.UNAUTHORIZED);
        }
    }

    private Mono<Void> deny(ServerWebExchange exchange,
                            HttpStatus status) {

        exchange.getResponse()
                .setStatusCode(status);

        return exchange.getResponse()
                .setComplete();
    }

    @Override
    public int getOrder() {
        return -1;
    }
}