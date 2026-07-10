package com.auraceylon.auraceylon.controller;

import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.concurrent.TimeUnit;

/**
 * Ensures the browser tab icon shows the Aura Ceylon logo across ALL pages.
 * Many browsers request /favicon.ico directly, independent of per-page <link rel="icon">.
 */
@RestController
public class FaviconController {

    @GetMapping("/favicon.ico")
    public ResponseEntity<Resource> favicon() {
        // We reuse the existing logo (JPG) as the favicon payload.
        Resource logo = new ClassPathResource("static/images/Aura_ceylon_logo.jpg");
        if (!logo.exists()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .cacheControl(CacheControl.maxAge(7, TimeUnit.DAYS))
                .body(logo);
    }
}

