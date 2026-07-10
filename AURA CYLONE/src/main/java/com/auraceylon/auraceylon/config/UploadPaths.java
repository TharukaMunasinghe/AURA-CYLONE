package com.auraceylon.auraceylon.config;

import java.nio.file.Path;

/**
 * Physical directory for all public uploads (served under {@code /uploads/**}).
 *
 * NOTE: This must be a real filesystem directory that exists at runtime.
 * Do NOT point it at {@code src/main/resources/...} because packaged apps run
 * from a JAR/WAR and that source folder will not exist (especially on embedded
 * Tomcat where the working directory can be a temp folder).
 */
public final class UploadPaths {

    private UploadPaths() {}

    public static Path staticUploadsRoot() {
        // Prefer explicit override (useful in production):
        // - JVM: -Dauraceylon.upload.root=C:/data/auraceylon/uploads
        // - Env: AURA_UPLOAD_ROOT=C:/data/auraceylon/uploads
        String sys = System.getProperty("auraceylon.upload.root");
        if (sys != null && !sys.isBlank()) {
            return Path.of(sys.trim()).toAbsolutePath().normalize();
        }
        String env = System.getenv("AURA_UPLOAD_ROOT");
        if (env != null && !env.isBlank()) {
            return Path.of(env.trim()).toAbsolutePath().normalize();
        }

        // Default: stable, writable location that does NOT depend on Tomcat's CWD.
        // Windows note: embedded Tomcat often runs with a temp working directory;
        // writing under user.home avoids "path not found" surprises.
        return Path.of(System.getProperty("user.home"), ".auraceylon", "uploads")
                .toAbsolutePath()
                .normalize();
    }

    /**
     * Resolves a browser path such as {@code /uploads/qrcodes/BATCH-2026-001.png} to the real
     * file under {@link #staticUploadsRoot()} — the same layout {@code /uploads/**} uses at runtime.
     *
     * @return normalized absolute path, or {@code null} if the URL is not under {@code /uploads/}
     *         or escapes the upload root
     */
    public static Path resolveUploadedFile(String webPath) {
        if (webPath == null || webPath.isBlank()) {
            return null;
        }
        String p = webPath.trim();
        if (p.startsWith("/")) {
            p = p.substring(1);
        }
        if (!p.startsWith("uploads/")) {
            return null;
        }
        String relative = p.substring("uploads/".length());
        if (relative.isEmpty() || relative.contains("..")) {
            return null;
        }
        Path root = staticUploadsRoot().normalize();
        Path file = root.resolve(relative).normalize();
        if (!file.startsWith(root)) {
            return null;
        }
        return file;
    }
}
