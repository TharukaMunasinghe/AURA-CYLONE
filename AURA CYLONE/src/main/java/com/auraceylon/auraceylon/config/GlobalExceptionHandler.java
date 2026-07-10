package com.auraceylon.auraceylon.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Central exception handler that renders friendly error pages
 * instead of Spring's default whitelabel.
 *
 *   - 404 (missing URL or static resource) → error/404.html
 *   - 403 (access denied) is left to Spring Security's redirect
 *   - anything else → error/500.html
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    // Missing @Controller mapping (spring.mvc.throw-exception-if-no-handler-found=true)
    @ExceptionHandler(NoHandlerFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleNoHandler(HttpServletRequest req, Model model) {
        model.addAttribute("path", req.getRequestURI());
        return "error/404";
    }

    // Missing static resource (Spring Boot 3.x throws this instead of NoHandler)
    @ExceptionHandler(NoResourceFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleNoResource(HttpServletRequest req, Model model) {
        model.addAttribute("path", req.getRequestURI());
        return "error/404";
    }

    // Let Spring Security manage access-denied redirects — don't swallow here
    @ExceptionHandler(AccessDeniedException.class)
    public String handleAccessDenied(AccessDeniedException ex) {
        throw ex;
    }

    // Generic fallback
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public String handleGeneric(Exception ex, HttpServletRequest req, Model model) {
        model.addAttribute("path", req.getRequestURI());
        model.addAttribute("message",
                ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName());
        return "error/500";
    }
}
