package com.banking.notification.filter;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.UUID;

/**
 * Filter to handle correlation IDs for distributed tracing.
 * Extracts or generates correlation ID and adds it to MDC for logging.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@Slf4j
public class CorrelationIdFilter implements Filter {

    private static final String CORRELATION_ID_HEADER = "X-Correlation-ID";
    private static final String REQUEST_ID_HEADER = "X-Request-ID";
    private static final String MDC_CORRELATION_ID_KEY = "correlationId";
    private static final String MDC_REQUEST_ID_KEY = "requestId";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        try {
            // Extract or generate correlation ID
            String correlationId = extractCorrelationId(httpRequest);
            String requestId = extractRequestId(httpRequest);

            // Add to MDC for logging
            MDC.put(MDC_CORRELATION_ID_KEY, correlationId);
            MDC.put(MDC_REQUEST_ID_KEY, requestId);

            // Add to response headers for tracking
            httpResponse.setHeader(CORRELATION_ID_HEADER, correlationId);
            httpResponse.setHeader(REQUEST_ID_HEADER, requestId);

            log.debug("Request processed with correlationId: {}, requestId: {}", correlationId, requestId);

            // Continue filter chain
            chain.doFilter(request, response);
        } finally {
            // Clean up MDC to prevent memory leaks
            MDC.remove(MDC_CORRELATION_ID_KEY);
            MDC.remove(MDC_REQUEST_ID_KEY);
        }
    }

    /**
     * Extract correlation ID from request header or generate new one
     */
    private String extractCorrelationId(HttpServletRequest request) {
        String correlationId = request.getHeader(CORRELATION_ID_HEADER);

        if (correlationId == null || correlationId.trim().isEmpty()) {
            correlationId = generateId();
            log.debug("No correlation ID found in request, generated new one: {}", correlationId);
        }

        return correlationId;
    }

    /**
     * Extract request ID from request header or generate new one
     */
    private String extractRequestId(HttpServletRequest request) {
        String requestId = request.getHeader(REQUEST_ID_HEADER);

        if (requestId == null || requestId.trim().isEmpty()) {
            requestId = generateId();
        }

        return requestId;
    }

    /**
     * Generate a unique ID using UUID
     */
    private String generateId() {
        return UUID.randomUUID().toString();
    }

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        log.info("CorrelationIdFilter initialized");
    }

    @Override
    public void destroy() {
        log.info("CorrelationIdFilter destroyed");
    }
}
