package br.com.panelward.shared.observability;

import br.com.panelward.shared.config.CorsConfig;
import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerMapping;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RequestLoggingFilter extends OncePerRequestFilter{

    private static final Logger log = 
        LoggerFactory.getLogger(RequestLoggingFilter.class);
        
    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {

        String requestId= UUID.randomUUID().toString();

        long start = System.nanoTime();

        response.setHeader("X-Request-ID", requestId);

        try (var ignored = MDC.putCloseable(
            "requestId", 
            requestId
        )) {
            boolean completed = false;

            try {

                filterChain.doFilter(request, response);
                completed = true;
            } finally {
                long elapseMs = TimeUnit.NANOSECONDS.toMillis(
                    System.nanoTime()-start
                );

                Object pattern = request.getAttribute(
                    HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE
                );

                String route = pattern == null
                ? "unmapped"
                : pattern.toString();

                log.info(
                    "HTTP method={} route={} status={} elapseMs={} outcome={}",
                    request.getMethod(),
                    route,
                    response.getStatus(),
                    elapseMs,
                    completed ? "completed" : "aborted"
                );
            }
        }
    }
}
