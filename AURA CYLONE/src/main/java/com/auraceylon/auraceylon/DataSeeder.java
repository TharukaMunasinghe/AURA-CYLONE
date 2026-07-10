package com.auraceylon.auraceylon;

import com.auraceylon.auraceylon.entity.Batch;
import com.auraceylon.auraceylon.entity.ProductSubmission;
import com.auraceylon.auraceylon.entity.User;
import com.auraceylon.auraceylon.repository.BatchRepository;
import com.auraceylon.auraceylon.repository.ProductSubmissionRepository;
import com.auraceylon.auraceylon.repository.UserRepository;
import com.auraceylon.auraceylon.service.BatchService;
import com.auraceylon.auraceylon.service.DemoDataRemovalService;
import com.auraceylon.auraceylon.service.FarmerQRService;
import com.auraceylon.auraceylon.service.ProductSubmissionQRService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Startup maintenance only: no demo catalogue, farmers, or orders.
 * Creates a default admin when the database has no users; back-fills legacy
 * rows (submission image URLs, batch status, missing QR/trace files) for data you enter yourself.
 * On every startup, {@link DemoDataRemovalService} strips any legacy bundled demo accounts and
 * batches so QR/trace URLs no longer point at seeded placeholders.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private final DemoDataRemovalService demoDataRemovalService;
    private final UserRepository userRepository;
    private final ProductSubmissionRepository submissionRepository;
    private final BatchRepository batchRepository;
    private final PasswordEncoder passwordEncoder;
    private final FarmerQRService farmerQRService;
    private final BatchService batchService;
    private final ProductSubmissionQRService productSubmissionQRService;

    public DataSeeder(DemoDataRemovalService demoDataRemovalService,
                      UserRepository userRepository,
                      ProductSubmissionRepository submissionRepository,
                      BatchRepository batchRepository,
                      PasswordEncoder passwordEncoder,
                      FarmerQRService farmerQRService,
                      BatchService batchService,
                      ProductSubmissionQRService productSubmissionQRService) {
        this.demoDataRemovalService = demoDataRemovalService;
        this.userRepository = userRepository;
        this.submissionRepository = submissionRepository;
        this.batchRepository = batchRepository;
        this.passwordEncoder = passwordEncoder;
        this.farmerQRService = farmerQRService;
        this.batchService = batchService;
        this.productSubmissionQRService = productSubmissionQRService;
    }

    @Override
    public void run(String... args) {
        int purged = demoDataRemovalService.removeLegacySeededDemo();
        if (purged > 0) {
            System.out.println("DataSeeder: legacy demo cleanup removed ~" + purged + " row(s) (coded batches + demo accounts + matching admin products).");
        }

        healStaleProductImageUrls();
        healMissingBatchStatus();

        if (userRepository.count() == 0) {
            User admin = new User();
            admin.setFullName("System Admin");
            admin.setEmail("admin@auraceylon.com");
            admin.setPassword(passwordEncoder.encode("admin123"));
            admin.setRole(User.Role.ADMIN);
            admin.setIsActive(true);
            admin.setIsVerified(false);
            userRepository.save(admin);
            System.out.println("DataSeeder: Empty database — created admin@auraceylon.com (password: admin123).");
            System.out.println("          Register farmers and approve listings via the app; /shop fills from real submissions.");
        }

        ensureTraceabilityArtifacts();
    }

    /**
     * Clears remote/legacy image URLs on submissions so the shop falls back to
     * canonical stock art unless the farmer uploaded under /uploads/.
     */
    private void healStaleProductImageUrls() {
        var all = submissionRepository.findAll();
        int healed = 0;
        for (ProductSubmission s : all) {
            String url = s.getProductImageUrl();
            if (url == null) continue;
            String trimmed = url.trim();
            boolean isRealUpload = trimmed.startsWith("/uploads/");
            boolean isLocalStock = trimmed.startsWith("/images/spices/");
            if (!isRealUpload && !isLocalStock) {
                s.setProductImageUrl(null);
                healed++;
            }
        }
        if (healed > 0) {
            submissionRepository.saveAll(all);
        }
    }

    private static int safe(Integer n) {
        return n == null ? 0 : n;
    }

    private void healMissingBatchStatus() {
        var all = batchRepository.findAll();
        int healed = 0;
        for (Batch b : all) {
            if (b.getStatus() != null) continue;
            int total = safe(b.getStock100g()) + safe(b.getStock250g()) + safe(b.getStock500g());
            b.setStatus(total == 0
                    ? Batch.Status.OUT_OF_STOCK
                    : (total <= 20 ? Batch.Status.LOW_STOCK : Batch.Status.AVAILABLE));
            batchRepository.save(b);
            healed++;
        }
        if (healed > 0) {
            System.out.println("DataSeeder: back-filled Batch.status on " + healed + " legacy row(s).");
        }
    }

    /**
     * Ensures farmer, submission, and batch QR files exist for rows created through the UI
     * (same services as production flows).
     */
    private void ensureTraceabilityArtifacts() {
        for (User u : userRepository.findByRole(User.Role.FARMER)) {
            farmerQRService.ensureFarmerQrExists(u);
        }
        for (ProductSubmission sub : submissionRepository.findAll()) {
            if (sub.getStatus() != ProductSubmission.Status.APPROVED) continue;
            boolean missingTrace = sub.getTraceCode() == null || sub.getTraceCode().isBlank();
            boolean missingQr = sub.getQrCodePath() == null || sub.getQrCodePath().isBlank();
            if (missingTrace || missingQr) {
                productSubmissionQRService.ensureQrFor(sub);
            }
        }
        for (Batch b : batchRepository.findAll()) {
            if (b.getBatchCode() == null || b.getBatchCode().isBlank()) continue;
            if (b.getQrCodePath() == null || b.getQrCodePath().isBlank()) {
                String path = batchService.generateQRCode(b.getBatchCode());
                if (path != null) {
                    b.setQrCodePath(path);
                    batchRepository.save(b);
                }
            }
            batchService.refreshStatus(b);
        }
    }
}
