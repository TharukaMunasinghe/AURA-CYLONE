package com.auraceylon.auraceylon.controller;

import com.auraceylon.auraceylon.config.UploadPaths;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

/**
 * Serves files under {@code /uploads/**} from disk (not from the JAR classpath).
 */
@RestController
public class UploadServeController {

    private static final Logger log = LoggerFactory.getLogger(UploadServeController.class);

    @GetMapping("/uploads/**")
    public ResponseEntity<Resource> serveUpload(HttpServletRequest request) {
        try {
            String uri = request.getRequestURI();
            String ctx = request.getContextPath();
            if (ctx != null && !ctx.isEmpty() && uri.startsWith(ctx)) {
                uri = uri.substring(ctx.length());
            }
            if (!uri.startsWith("/uploads/")) {
                return ResponseEntity.notFound().build();
            }
            Path file = UploadPaths.resolveUploadedFile(uri);
            if (file == null || !Files.isRegularFile(file)) {
                return ResponseEntity.notFound().build();
            }
            String relative = uri.substring("/uploads/".length());

            return buildFileResponse(file, relative);
        } catch (Exception e) {
            log.warn("Could not serve upload: {}", e.getMessage());
            return ResponseEntity.internalServerError().build();
        }
    }

    private ResponseEntity<Resource> buildFileResponse(Path file, String relativeForType) {
        try {
            FileSystemResource resource = new FileSystemResource(file);
            MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;
            String probed = Files.probeContentType(file);
            String rel = relativeForType.toLowerCase();
            if (probed != null) {
                try {
                    mediaType = MediaType.parseMediaType(probed);
                } catch (Exception ignored) {
                    mediaType = guessImageType(rel);
                }
            } else {
                mediaType = guessImageType(rel);
            }

            return ResponseEntity.ok()
                    .contentType(mediaType)
                    .cacheControl(CacheControl.maxAge(1, TimeUnit.HOURS))
                    .body(resource);
        } catch (Exception e) {
            log.warn("Could not build file response: {}", e.getMessage());
            return ResponseEntity.internalServerError().build();
        }
    }

    private static MediaType guessImageType(String relativeLowercase) {
        if (relativeLowercase.endsWith(".png")) {
            return MediaType.IMAGE_PNG;
        }
        if (relativeLowercase.endsWith(".jpg") || relativeLowercase.endsWith(".jpeg")) {
            return MediaType.IMAGE_JPEG;
        }
        if (relativeLowercase.endsWith(".gif")) {
            return MediaType.IMAGE_GIF;
        }
        if (relativeLowercase.endsWith(".webp")) {
            return MediaType.parseMediaType("image/webp");
        }
        return MediaType.APPLICATION_OCTET_STREAM;
    }
}
