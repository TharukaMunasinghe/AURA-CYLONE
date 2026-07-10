package com.auraceylon.auraceylon.service;

import com.auraceylon.auraceylon.entity.Batch;
import com.auraceylon.auraceylon.entity.FarmerProfile;
import com.auraceylon.auraceylon.entity.ProductSubmission;
import com.auraceylon.auraceylon.config.UploadPaths;
import com.auraceylon.auraceylon.repository.BatchRepository;
import com.auraceylon.auraceylon.repository.FarmerProfileRepository;
import com.auraceylon.auraceylon.repository.ProductSubmissionRepository;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class BatchService {

    @Autowired private BatchRepository batchRepository;
    @Autowired private ProductSubmissionRepository submissionRepository;
    @Autowired private FarmerProfileRepository farmerProfileRepository;

    private static final BigDecimal COMMISSION_RATE  = new BigDecimal("0.15");
    private static final String QR_URL_PREFIX        = "/uploads/qrcodes/";

    // ──────────────────────────────────────────────
    //  CREATE BATCH — sachets auto-calculated
    //  pct100g + pct250g + pct500g should sum to 100
    // ──────────────────────────────────────────────
    public Batch createBatch(Long submissionId,
                             BigDecimal processingCost,
                             BigDecimal packagingCost,
                             BigDecimal sellingPricePerKg,
                             int pct100g, int pct250g, int pct500g,
                             String labResults,
                             String notes) {

        ProductSubmission sub = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new RuntimeException("Submission not found"));

        BigDecimal qty = sub.getQuantityKg();
        if (qty == null || qty.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Submission must have a positive quantity (kg) before a batch can be created.");
        }
        if (sellingPricePerKg == null || sellingPricePerKg.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Selling price per kg must be greater than zero.");
        }
        if (sub.getPricePerKg() == null || sub.getPricePerKg().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Submission must have a positive farmer supply price per kg for cost calculations.");
        }
        BigDecimal supplyVal  = sub.getPricePerKg().multiply(qty);
        BigDecimal commission = supplyVal.multiply(COMMISSION_RATE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal farmerPay  = supplyVal.subtract(commission);
        BigDecimal totalCost  = farmerPay
                .add(processingCost != null ? processingCost : BigDecimal.ZERO)
                .add(packagingCost  != null ? packagingCost  : BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal revenue    = sellingPricePerKg.multiply(qty).setScale(2, RoundingMode.HALF_UP);
        BigDecimal profit     = revenue.subtract(totalCost).setScale(2, RoundingMode.HALF_UP);

        // ── SACHET CALCULATION ──
        // totalGrams = quantityKg * 1000
        // allocate pct100g% to 100g sachets, etc.
        long totalGrams = qty.multiply(new BigDecimal("1000")).longValue();

        long grams100 = totalGrams * pct100g / 100;
        long grams250 = totalGrams * pct250g / 100;
        long grams500 = totalGrams - grams100 - grams250; // remainder goes to 500g

        long n100 = grams100 / 100;
        long n250 = grams250 / 250;
        long n500 = grams500 / 500;
        if (n100 > Integer.MAX_VALUE || n250 > Integer.MAX_VALUE || n500 > Integer.MAX_VALUE) {
            throw new IllegalArgumentException(
                    "Quantity is too large for automatic sachet counts. Reduce kg or create the batch manually.");
        }
        int count100g = (int) n100;
        int count250g = (int) n250;
        int count500g = (int) n500;

        // ── SACHET PRICES (based on selling price per kg) ──
        // Exact proportional pricing (no extra pack premium):
        // 100g = 0.1kg, 250g = 0.25kg, 500g = 0.5kg
        BigDecimal price100g = proportionalPackPrice(sellingPricePerKg, new BigDecimal("0.1"));
        BigDecimal price250g = proportionalPackPrice(sellingPricePerKg, new BigDecimal("0.25"));
        BigDecimal price500g = proportionalPackPrice(sellingPricePerKg, new BigDecimal("0.5"));

        String batchCode = generateBatchCode();
        String qrPath    = generateQRCode(batchCode);

        Batch batch = new Batch();
        batch.setBatchCode(batchCode);
        batch.setSubmission(sub);
        batch.setQuantityKg(qty);
        batch.setProcessingCost(processingCost != null ? processingCost : BigDecimal.ZERO);
        batch.setPackagingCost(packagingCost   != null ? packagingCost  : BigDecimal.ZERO);
        batch.setSellingPricePerKg(sellingPricePerKg);
        batch.setTotalCost(totalCost);
        batch.setCommissionAmount(commission);
        batch.setProfit(profit);
        batch.setSachets100g(count100g);
        batch.setSachets250g(count250g);
        batch.setSachets500g(count500g);
        batch.setStock100g(count100g);   // initial stock = total sachets
        batch.setStock250g(count250g);
        batch.setStock500g(count500g);
        batch.setPrice100g(price100g);
        batch.setPrice250g(price250g);
        batch.setPrice500g(price500g);
        batch.setQrCodePath(qrPath);
        batch.setLabResults(labResults);
        batch.setNotes(notes);
        batch.setIsPublished(true); // auto-publish to shop

        return batchRepository.save(batch);
    }

    private BigDecimal proportionalPackPrice(BigDecimal sellingPricePerKg, BigDecimal kgFraction) {
        if (sellingPricePerKg == null || kgFraction == null) return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        return sellingPricePerKg.multiply(kgFraction).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Ensures the stored sachet prices match the current proportional pricing rule.
     * Useful for older batches created before the rule was corrected.
     */
    public Batch ensurePackPricesUpToDate(Batch batch) {
        if (batch == null) return null;
        BigDecimal base = batch.getSellingPricePerKg();
        if (base == null) return batch;

        BigDecimal p100 = proportionalPackPrice(base, new BigDecimal("0.1"));
        BigDecimal p250 = proportionalPackPrice(base, new BigDecimal("0.25"));
        BigDecimal p500 = proportionalPackPrice(base, new BigDecimal("0.5"));

        boolean changed = false;
        if (batch.getPrice100g() == null || batch.getPrice100g().compareTo(p100) != 0) { batch.setPrice100g(p100); changed = true; }
        if (batch.getPrice250g() == null || batch.getPrice250g().compareTo(p250) != 0) { batch.setPrice250g(p250); changed = true; }
        if (batch.getPrice500g() == null || batch.getPrice500g().compareTo(p500) != 0) { batch.setPrice500g(p500); changed = true; }

        return changed ? batchRepository.save(batch) : batch;
    }

    // ── Overload for backward-compat (default 40/40/20 split) ──
    public Batch createBatch(Long submissionId,
                             BigDecimal processingCost,
                             BigDecimal packagingCost,
                             BigDecimal sellingPricePerKg,
                             String labResults,
                             String notes) {
        return createBatch(submissionId, processingCost, packagingCost,
                sellingPricePerKg, 40, 40, 20, labResults, notes);
    }

    // ── GENERATE QR CODE PNG ──
    public String generateQRCode(String code) {
        try {
            Path dir = UploadPaths.staticUploadsRoot().resolve("qrcodes").normalize();
            Files.createDirectories(dir);
            String filename = code + ".png";
            String traceUrl = "http://localhost:8080/trace/" + code;

            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix matrix    = writer.encode(traceUrl, BarcodeFormat.QR_CODE, 300, 300);
            MatrixToImageWriter.writeToPath(matrix, "PNG", dir.resolve(filename));

            return QR_URL_PREFIX + filename;
        } catch (WriterException | IOException e) {
            return null;
        }
    }

    private String generateBatchCode() {
        String year = String.valueOf(LocalDateTime.now().getYear());
        long sequence = batchRepository.count() + 1;
        String code = String.format("BATCH-%s-%03d", year, sequence);

        // Keep incrementing until we find a free code. This avoids collisions
        // when older rows were deleted or seeded with non-contiguous sequences.
        while (batchRepository.existsByBatchCode(code)) {
            sequence++;
            code = String.format("BATCH-%s-%03d", year, sequence);
        }
        return code;
    }

    public List<Batch> getAllBatches()                         { return batchRepository.findAllByOrderByCreatedAtDesc(); }
    public Optional<Batch> getByBatchCode(String code)        { return batchRepository.findByBatchCode(code); }

    /**
     * Batch + submission + farmer in one query. Required for public trace / batch
     * Thymeleaf views when {@code spring.jpa.open-in-view=false} (otherwise nested
     * lazy associations fail during template rendering).
     */
    public Optional<Batch> getByBatchCodeForTraceView(String rawCode) {
        if (rawCode == null || rawCode.isBlank()) return Optional.empty();
        String code = rawCode.trim().replaceAll("[^A-Za-z0-9\\-_]", "").toUpperCase();
        if (code.isEmpty()) return Optional.empty();
        // Resolve by code, then reload by primary key so the graph is always the
        // single batch row (avoids rare duplicate-root rows from join fetch).
        return batchRepository.findByBatchCodeWithSubmissionFarmer(code)
                .map(Batch::getId)
                .flatMap(batchRepository::findByIdWithSubmissionFarmer);
    }

    /**
     * Farmer profile with certification lists initialized (lazy element collections)
     * so {@code public/trace} can render with {@code spring.jpa.open-in-view=false}.
     * Uses {@code user_id} explicitly so the profile always matches the submission's farmer.
     */
    @Transactional(readOnly = true)
    public FarmerProfile farmerProfileForTraceViewByUserId(Long farmerUserId) {
        if (farmerUserId == null) return null;
        return farmerProfileRepository.findByUser_Id(farmerUserId)
                .map(fp -> {
                    fp.getCertificationUrls().size();
                    fp.getCertificationNames().size();
                    return fp;
                })
                .orElse(null);
    }
    public Optional<Batch> getById(Long id)                   { return batchRepository.findById(id); }
    public List<Batch> getPublishedBatches()                   { return batchRepository.findByIsPublishedTrueOrderByCreatedAtDesc(); }
    public List<ProductSubmission> getApprovedSubmissions()    { return submissionRepository.findByStatusOrderByCreatedAtDesc(ProductSubmission.Status.APPROVED); }

    // ── Fetch the latest batch linked to a specific submission (for QR display) ──
    public Optional<Batch> getBatchBySubmissionId(Long submissionId) {
        return batchRepository.findFirstBySubmission_IdOrderByCreatedAtDesc(submissionId);
    }

    // ── Lifecycle status ────────────────────────────────────────────────
    // The Batch.Status enum is the single source of truth for "is this
    // batch ready to ship?" across admin/farmer/public views. Derive it
    // from the remaining sachet stock, but never overwrite ARCHIVED —
    // that's a terminal state only an admin can set or clear.
    private static final int LOW_STOCK_THRESHOLD_SACHETS = 20;

    public int remainingSachets(Batch b) {
        if (b == null) return 0;
        return safe(b.getStock100g()) + safe(b.getStock250g()) + safe(b.getStock500g());
    }

    private static int safe(Integer n) { return n == null ? 0 : n; }

    /**
     * Recomputes and persists the Batch.Status based on remaining stock.
     * Safe to call from any flow that mutates stock. No-op when the batch
     * is archived.
     */
    public Batch refreshStatus(Batch batch) {
        if (batch == null || batch.getStatus() == Batch.Status.ARCHIVED) return batch;
        int total = remainingSachets(batch);
        Batch.Status derived = total == 0
                ? Batch.Status.OUT_OF_STOCK
                : (total <= LOW_STOCK_THRESHOLD_SACHETS
                    ? Batch.Status.LOW_STOCK
                    : Batch.Status.AVAILABLE);
        if (derived != batch.getStatus()) {
            batch.setStatus(derived);
            return batchRepository.save(batch);
        }
        return batch;
    }

    /** Admin action — permanently removes batch from the shop. */
    public void archive(Long batchId) {
        batchRepository.findById(batchId).ifPresent(b -> {
            b.setStatus(Batch.Status.ARCHIVED);
            b.setIsPublished(false);
            batchRepository.save(b);
        });
    }

    /** Admin action — takes a batch out of archive and recomputes status. */
    public void unarchive(Long batchId) {
        batchRepository.findById(batchId).ifPresent(b -> {
            b.setStatus(Batch.Status.AVAILABLE);
            b.setIsPublished(true);
            batchRepository.save(b);
            refreshStatus(b);
        });
    }

    // ── Build a submissionId → Batch lookup map for dashboards ──
    // Used so templates can show QR code / batch info per submission in one lookup.
    public java.util.Map<Long, Batch> buildSubmissionBatchMap(List<ProductSubmission> submissions) {
        java.util.Map<Long, Batch> map = new java.util.HashMap<>();
        for (ProductSubmission s : submissions) {
            if (s.getStatus() == ProductSubmission.Status.APPROVED) {
                batchRepository.findFirstBySubmission_IdOrderByCreatedAtDesc(s.getId())
                        .ifPresent(b -> map.put(s.getId(), b));
            }
        }
        return map;
    }
}