package com.auraceylon.auraceylon.controller;

import com.auraceylon.auraceylon.config.UploadPaths;
import com.auraceylon.auraceylon.entity.Batch;
import com.auraceylon.auraceylon.entity.ProductSubmission;
import com.auraceylon.auraceylon.repository.ProductSubmissionRepository;
import com.auraceylon.auraceylon.service.BatchService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Public QR-code download endpoint.
 *
 * Lives at /qr/** (not /admin or /farmer) so that BOTH admin and farmer
 * dashboards can link to the same download URL. Files live under
 * {@link UploadPaths#staticUploadsRoot()} (same as {@code /uploads/**}),
 * not under {@code src/main/resources/static}.
 */
@Controller
@RequestMapping("/qr")
public class QrDownloadController {

    @Autowired private BatchService batchService;
    @Autowired private ProductSubmissionRepository submissionRepository;

    @GetMapping("/batch/{id}")
    public ResponseEntity<Resource> downloadBatchQrById(@PathVariable Long id) {
        return batchService.getById(id)
                .map(this::serveBatchQr)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/batch/code/{code}")
    public ResponseEntity<Resource> downloadBatchQrByCode(@PathVariable String code) {
        return batchService.getByBatchCode(code)
                .map(this::serveBatchQr)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /**
     * Batch traceability QR for the published batch linked to this submission
     * (same image as {@code batch.qrCodePath}).
     */
    @GetMapping("/submission/{submissionId}")
    public ResponseEntity<Resource> downloadBatchQrBySubmission(@PathVariable Long submissionId) {
        return batchService.getBatchBySubmissionId(submissionId)
                .map(this::serveBatchQr)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /**
     * Farmer “product” QR (submission trace) under {@code /uploads/product-qr/…}.
     */
    @GetMapping("/product-submission/{submissionId}")
    public ResponseEntity<Resource> downloadProductSubmissionQr(@PathVariable Long submissionId) {
        return submissionRepository.findById(submissionId)
                .map(this::serveSubmissionQr)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    private ResponseEntity<Resource> serveBatchQr(Batch batch) {
        if (batch.getQrCodePath() == null || batch.getQrCodePath().isBlank()) {
            return ResponseEntity.notFound().build();
        }
        Path file = UploadPaths.resolveUploadedFile(batch.getQrCodePath());
        if (file == null || !Files.isRegularFile(file)) {
            return ResponseEntity.notFound().build();
        }
        String downloadName = safeFilename(batch.getBatchCode() + "-QR.png");
        return attachment(file, downloadName);
    }

    private ResponseEntity<Resource> serveSubmissionQr(ProductSubmission submission) {
        String path = submission.getQrCodePath();
        if (path == null || path.isBlank()) {
            return ResponseEntity.notFound().build();
        }
        Path file = UploadPaths.resolveUploadedFile(path);
        if (file == null || !Files.isRegularFile(file)) {
            return ResponseEntity.notFound().build();
        }
        String base = submission.getTraceCode() != null && !submission.getTraceCode().isBlank()
                ? submission.getTraceCode()
                : ("submission-" + submission.getId());
        return attachment(file, safeFilename(base + "-QR.png"));
    }

    private static ResponseEntity<Resource> attachment(Path file, String downloadName) {
        Resource resource = new FileSystemResource(file);
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + downloadName + "\"")
                .body(resource);
    }

    /** Keep filename header safe for older browsers. */
    private static String safeFilename(String name) {
        return name.replaceAll("[^A-Za-z0-9._\\-]", "_");
    }
}
