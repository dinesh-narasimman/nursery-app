package com.example.orderService.Feign;

import feign.RequestInterceptor;
import io.micrometer.tracing.Tracer;
import org.slf4j.MDC;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FeignMdcConfig {

    private final Tracer tracer;

    public FeignMdcConfig(Tracer tracer) {
        this.tracer = tracer;
    }

    @Bean
    public RequestInterceptor correlationIdInterceptor() {
        return requestTemplate -> {
            String correlationId = MDC.get("correlationId");
            if (correlationId != null) {
                requestTemplate.header("X-Correlation-Id", correlationId);
            }
            var currentSpan = tracer.currentSpan();
            System.out.println("DEBUG: currentSpan = " + currentSpan); // temporary
            if (tracer.currentSpan() != null) {
                var context = tracer.currentSpan().context();
                requestTemplate.header("X-B3-TraceId", context.traceId());
                requestTemplate.header("X-B3-SpanId", context.spanId());
                requestTemplate.header("X-B3-ParentSpanId", context.spanId());
                requestTemplate.header("X-B3-Sampled", "1");
            }
        };
    }
}