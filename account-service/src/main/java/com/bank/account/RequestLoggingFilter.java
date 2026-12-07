package com.bank.account;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Logs every API call with the caller and the X-Request-Id sent by transaction-service,
 * so one transfer can be followed across both services' logs.
 */
@Component
public class RequestLoggingFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RequestLoggingFilter.class);

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String requestId = req.getHeader("X-Request-Id");
        String caller = req.getHeader("X-Caller");
        String query = req.getQueryString() == null ? "" : "?" + req.getQueryString();
        MDC.put("requestId", requestId == null ? "-" : requestId);
        long start = System.currentTimeMillis();
        try {
            log.info("[{}] <-- {} {}{} from {}", requestId, req.getMethod(), req.getRequestURI(), query,
                    caller != null ? caller : req.getRemoteAddr());
            chain.doFilter(req, res);
        } finally {
            log.info("[{}] --> {} {} ({} ms)", requestId, res.getStatus(), req.getRequestURI(),
                    System.currentTimeMillis() - start);
            MDC.remove("requestId");
        }
    }
}
