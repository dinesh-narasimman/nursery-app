package com.example.orderService.Filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Component
public class CorrelationIdFilter extends OncePerRequestFilter {

    public static final String CORRELATION_ID_HEADER = "X-Correlation-Id";
    public static final String MDC_KEY = "correlationId";

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        // 1. Try to get correlation ID from incoming request
        String correlationId =
                request.getHeader(CORRELATION_ID_HEADER);

        // 2. Generate one if it doesn't exist
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
        }

        // 3. Store it in MDC
        MDC.put(MDC_KEY, correlationId);

        // 4. Return the same ID in the response
        response.setHeader(
                CORRELATION_ID_HEADER,
                correlationId
        );

        try {
            // 5. Continue processing the request
            filterChain.doFilter(request, response);

        } finally {
            // 6. Very important: clean MDC after request completes
            MDC.clear();
        }
    }
}