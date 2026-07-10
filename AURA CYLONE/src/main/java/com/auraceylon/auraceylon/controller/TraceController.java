package com.auraceylon.auraceylon.controller;

import com.auraceylon.auraceylon.entity.Batch;
import com.auraceylon.auraceylon.entity.FarmerProfile;
import com.auraceylon.auraceylon.entity.ProductSubmission;
import com.auraceylon.auraceylon.repository.ProductSubmissionRepository;
import com.auraceylon.auraceylon.service.BatchService;
import com.auraceylon.auraceylon.service.RecallNoticeService;
import com.auraceylon.auraceylon.service.ShopService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Controller
public class TraceController {

    @Autowired private BatchService batchService;
    @Autowired private ProductSubmissionRepository submissionRepository;
    @Autowired private ShopService shopService;
    @Autowired private RecallNoticeService recallService;

    /** Ceylon spices are considered best within ~24 months of harvest. */
    private static final int SHELF_LIFE_MONTHS = 24;

    // ─── QR TRACE (full: farmer + product + batch) ───────────────────────
    // Reached by scanning a batch QR code (the ZXing-generated PNGs encode
    // /trace/{code}) or by opening a direct QR-traceability URL. Always
    // shows the full story — farmer profile, product story, batch origin.
    @GetMapping("/trace/{batchCode}")
    public String tracePage(@PathVariable String batchCode, Model model) {
        String cleaned = batchCode == null ? "" : batchCode.trim().replaceAll("[^A-Za-z0-9\\-_]", "").toUpperCase();
        return batchService.getByBatchCodeForTraceView(batchCode)
                .map(batch -> {
                    Long farmerUid = batch.getSubmission() != null && batch.getSubmission().getFarmer() != null
                            ? batch.getSubmission().getFarmer().getId()
                            : null;
                    FarmerProfile farmerProfile = batchService.farmerProfileForTraceViewByUserId(farmerUid);
                    model.addAttribute("batch", batch);
                    model.addAttribute("farmerProfile", farmerProfile);
                    addTransparencyAttributes(batch, model);
                    return "public/trace";
                })
                .orElseGet(() -> {
                    model.addAttribute("searchedCode",
                            cleaned.isEmpty() && batchCode != null ? batchCode : cleaned);
                    return "public/trace-not-found";
                });
    }

    // ─── BATCH TRACE (product-only view) ─────────────────────────────────
    // Reached from the /batches catalogue. Deliberately omits farmer details
    // so this page is a lightweight product+batch snapshot — farmer profile
    // stays gated behind a QR scan for stronger provenance signalling.
    @GetMapping("/batch/{batchCode}")
    public String batchProductPage(@PathVariable String batchCode, Model model) {
        String raw = batchCode == null ? "" : batchCode.trim();
        String cleaned = raw.replaceAll("[^A-Za-z0-9\\-_]", "").toUpperCase();
        // Enforce full batch code format to avoid confusing "not found" for partial input.
        // Expected: BATCH-YYYY-NNN (e.g. BATCH-2026-022)
        boolean full = cleaned.matches("^BATCH-\\d{4}-\\d{3}$");
        boolean looksLikeSuffix = cleaned.matches("^\\d{4}-\\d{3}$");
        boolean looksLikeBatchPrefix = cleaned.startsWith("BATCH-") && !full;

        if (!full) {
            model.addAttribute("searchedCode", raw);
            if (looksLikeSuffix) {
                model.addAttribute("hint", "Please include the full batch code prefix, e.g. BATCH-" + cleaned + ".");
            } else if (looksLikeBatchPrefix) {
                model.addAttribute("hint", "Please enter the full batch code like BATCH-2026-022.");
            } else {
                model.addAttribute("hint", "Please enter a valid batch code like BATCH-2026-022.");
            }
            return "public/trace-not-found";
        }

        return batchService.getByBatchCodeForTraceView(cleaned)
                .map(batch -> {
                    model.addAttribute("batch", batch);
                    addTransparencyAttributes(batch, model);
                    return "public/batch-trace";
                })
                .orElseGet(() -> {
                    model.addAttribute("searchedCode", cleaned);
                    return "public/trace-not-found";
                });
    }

    // ─── SUBMISSION TRACE (farmer + product submission, before batch approval) ─────
    // Reached by scanning a farmer's product-submission QR code (encodes /trace/submission/SUB-...).
    @GetMapping("/trace/submission/{traceCode}")
    public String submissionTrace(@PathVariable String traceCode, Model model) {
        if (traceCode == null) return "public/trace-not-found";
        String cleaned = traceCode.trim().replaceAll("[^A-Za-z0-9\\-_]", "").toUpperCase();
        if (!cleaned.startsWith("SUB-")) {
            model.addAttribute("searchedCode", cleaned);
            return "public/trace-not-found";
        }
        return submissionRepository.findByTraceCode(cleaned)
                .map(ProductSubmission::getId)
                .flatMap(submissionRepository::findByIdWithFarmer)
                .map(sub -> {
                    Long farmerUid = sub.getFarmer() != null ? sub.getFarmer().getId() : null;
                    FarmerProfile fp = batchService.farmerProfileForTraceViewByUserId(farmerUid);
                    model.addAttribute("submission", sub);
                    model.addAttribute("farmerProfile", fp);
                    model.addAttribute("canonicalName", shopService.canonicalize(sub.getSpiceName()));
                    return "public/submission-trace";
                })
                .orElseGet(() -> {
                    model.addAttribute("searchedCode", cleaned);
                    return "public/trace-not-found";
                });
    }

    @GetMapping("/trace")
    public String traceSearch(@RequestParam(required = false) String code, Model model) {
        // With a code → look up the batch and forward to the trace page
        if (code != null && !code.isBlank()) {
            // Support full trace URLs (copy/paste from a scanner app) —
            // e.g. "http://localhost:8080/trace/BATCH-2026-003" → BATCH-2026-003
            String cleaned = code.trim();
            // Support submission trace URLs too:
            // e.g. "http://localhost:8080/trace/submission/SUB-2026-000123"
            if (cleaned.contains("/trace/submission/")) {
                String t = cleaned.substring(cleaned.lastIndexOf("/trace/submission/") + 18);
                return "redirect:/trace/submission/" + t;
            }
            if (cleaned.contains("/trace/")) {
                cleaned = cleaned.substring(cleaned.lastIndexOf("/trace/") + 7);
            }
            cleaned = cleaned.replaceAll("[^A-Za-z0-9\\-_]", "").toUpperCase();

            final String lookup = cleaned;
            return batchService.getByBatchCodeForTraceView(lookup)
                    .map(batch -> {
                        Long farmerUid = batch.getSubmission() != null && batch.getSubmission().getFarmer() != null
                                ? batch.getSubmission().getFarmer().getId()
                                : null;
                        FarmerProfile fp = batchService.farmerProfileForTraceViewByUserId(farmerUid);
                        model.addAttribute("batch", batch);
                        model.addAttribute("farmerProfile", fp);
                        addTransparencyAttributes(batch, model);
                        return "public/trace";
                    })
                    .orElseGet(() -> {
                        model.addAttribute("searchedCode", lookup);
                        return "public/trace-not-found";
                    });
        }

        // No code → show the QR scanner landing page
        model.addAttribute("recentBatches", availableBatches()
                .stream().limit(6).toList());
        return "public/trace-landing";
    }

    // ─── BATCH TRACE CATALOGUE ────────────────────────────────────────────
    // Public browsable list of available published batches.
    // Search is intentionally limited to batch codes only (BATCH-YYYY-NNN).
    @GetMapping("/batches")
    public String batches(@RequestParam(required = false) String q, Model model) {
        List<Batch> available = availableBatches();
        List<Batch> shown = available;

        if (q != null && !q.isBlank()) {
            String needle = q.trim().toLowerCase();
            shown = available.stream().filter(b -> {
                String code   = b.getBatchCode() == null ? "" : b.getBatchCode().toLowerCase();
                return code.contains(needle);
            }).toList();
        }

        model.addAttribute("batches", shown);
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("totalCount", available.size());

        // Helpful hint when a user is trying to search by a batch code fragment
        if (q != null && !q.isBlank()) {
            String cleaned = q.trim().replaceAll("[^A-Za-z0-9\\-_]", "").toUpperCase();
            boolean full = cleaned.matches("^BATCH-\\d{4}-\\d{3}$");
            boolean suffix = cleaned.matches("^\\d{4}-\\d{3}$");
            boolean prefix = cleaned.startsWith("BATCH-") && !full;
            if (suffix) {
                model.addAttribute("batchSearchHint", "Tip: include the prefix. Example: BATCH-" + cleaned);
            } else if (prefix) {
                model.addAttribute("batchSearchHint", "Tip: enter the full code like BATCH-2026-022 (3 digits at the end).");
            }
        }
        return "public/batch-list";
    }

    // ─── AVAILABILITY FILTER ──────────────────────────────────────────────
    // A batch is "available" for public Batch Trace when it:
    //   1. is published,
    //   2. wraps a real Aura Ceylon spice (one of the 17 canonical names —
    //      filters out ad-hoc / test entries like "lemon puff"),
    //   3. has something the customer could actually buy — either a positive
    //      quantity or at least one pack size with stock > 0.
    private List<Batch> availableBatches() {
        return batchService.getPublishedBatches().stream()
                .filter(b -> b.getSubmission() != null)
                .filter(b -> shopService.canonicalize(b.getSubmission().getSpiceName()) != null)
                .filter(TraceController::hasStock)
                .toList();
    }

    private static boolean hasStock(Batch b) {
        if (b.getQuantityKg() != null && b.getQuantityKg().compareTo(BigDecimal.ZERO) > 0) return true;
        if (b.getStock100g() != null && b.getStock100g() > 0) return true;
        if (b.getStock250g() != null && b.getStock250g() > 0) return true;
        if (b.getStock500g() != null && b.getStock500g() > 0) return true;
        return false;
    }

    // ── Product transparency helpers ─────────────────────────────────────
    // Shared enrichers for every trace / batch view:
    //   • active recall/issue notice for the batch (shown as a banner),
    //   • packed & expiry dates derived from harvest date,
    //   • static storage / usage guidance per canonical spice.
    private void addTransparencyAttributes(Batch batch, Model model) {
        // Ensure pack prices are correct everywhere (older batches may have wrong values)
        batchService.ensurePackPricesUpToDate(batch);

        model.addAttribute("activeRecall",
                recallService.activeForBatch(batch).orElse(null));

        LocalDate packedDate = batch.getCreatedAt() == null
                ? null : batch.getCreatedAt().toLocalDate();
        LocalDate harvestDate = batch.getSubmission() == null
                ? null : batch.getSubmission().getHarvestDate();

        // Prefer the farmer-declared expiry date from the submission form.
        // If it's missing (older seeded rows / legacy data), fall back to
        // harvest date + default shelf life so the trace page always shows
        // something sensible to the customer.
        LocalDate farmerExpiry = batch.getSubmission() == null
                ? null : batch.getSubmission().getExpiryDate();
        LocalDate expiryDate = farmerExpiry != null
                ? farmerExpiry
                : (harvestDate == null ? null : harvestDate.plusMonths(SHELF_LIFE_MONTHS));
        boolean expired = expiryDate != null && expiryDate.isBefore(LocalDate.now());

        model.addAttribute("packedDate", packedDate);
        model.addAttribute("expiryDate", expiryDate);
        model.addAttribute("isExpired",  expired);

        String canonical = batch.getSubmission() == null
                ? null : shopService.canonicalize(batch.getSubmission().getSpiceName());
        model.addAttribute("canonicalName", canonical);
        model.addAttribute("storageTip", storageTipFor(canonical));
        model.addAttribute("usageTip",   usageTipFor(canonical));

        // Product image: prefer farmer upload, otherwise canonical spice image
        String img = (batch.getSubmission() != null) ? batch.getSubmission().getProductImageUrl() : null;
        if (img == null || img.isBlank()) {
            img = shopService.getImageForSpice(canonical);
        }
        model.addAttribute("productImageUrl", img);
    }

    private String storageTipFor(String spice) {
        if (spice == null) return "Store in a cool, dry place away from direct sunlight. Keep the lid tightly sealed.";
        return switch (spice) {
            case "Cinnamon", "Clove", "Cardamom", "Nutmeg", "Mace" ->
                    "Store whole in an airtight glass jar, away from heat and light. Ground spice keeps 6 months; whole pieces last 2+ years.";
            case "Pepper" ->
                    "Keep peppercorns whole in an airtight jar. Grind just before use to preserve the oils — shelf life 2–3 years whole.";
            case "Chili", "Turmeric", "Coriander", "Cumin", "Fennel", "Fenugreek", "Mustard" ->
                    "Store in an airtight container in a dry pantry. Use within 12 months for peak aroma.";
            case "Curry Leaves", "Pandan Leaves (Rempe)", "Lemongrass" ->
                    "Fresh: refrigerate wrapped in paper, 1–2 weeks. Dried: airtight jar, cool and dark, up to 6 months.";
            case "Ginger" ->
                    "Fresh root: refrigerate up to 3 weeks, or freeze whole. Dried powder: airtight jar, up to 12 months.";
            default ->
                    "Store in a cool, dry place away from direct sunlight. Keep the lid tightly sealed.";
        };
    }

    private String usageTipFor(String spice) {
        if (spice == null) return "Best added towards the end of cooking to preserve aroma.";
        return switch (spice) {
            case "Cinnamon"  -> "Add a stick to curries, rice, or milk-based desserts. Ceylon cinnamon is milder and sweeter than cassia.";
            case "Pepper"    -> "Crack fresh over finished dishes. Whole peppercorns infuse slowly in stocks and pickles.";
            case "Clove"     -> "Use sparingly — 2–4 whole cloves flavour an entire curry or pilaf.";
            case "Cardamom"  -> "Bruise the pod before use for desserts, tea, biryani, and spice blends.";
            case "Turmeric"  -> "Bloom in hot oil at the start of a curry to release colour and aroma.";
            case "Chili"     -> "Temper whole dried chilies in hot oil for tadka; add flakes at the end for heat without bitterness.";
            case "Nutmeg"    -> "Grate fresh over cream sauces, lamb, or baked goods. A little goes a long way.";
            case "Mace"      -> "Adds warmth to biryani and pickles — gentler than nutmeg, use 2–3 blades per dish.";
            case "Coriander" -> "Toast whole seeds, then grind for best flavour. Core of Sri Lankan curry powder.";
            case "Cumin"     -> "Dry-roast or temper in hot oil before adding to rice, dals, and curries.";
            case "Fennel"    -> "Use whole in fish curries, or chew seeds after meals as a digestive.";
            case "Fenugreek" -> "Temper a pinch in oil for fish curries and Sri Lankan parippu — avoid burning.";
            case "Mustard"   -> "Pop in hot oil at the start of a tempering for a nutty kick.";
            case "Curry Leaves"       -> "Tear fresh leaves into hot oil at the start of cooking — they bloom instantly.";
            case "Pandan Leaves (Rempe)" -> "Tie a knot and drop into rice or curry while cooking; remove before serving.";
            case "Lemongrass" -> "Bruise the stalk and simmer in broths, curries, or teas. Remove before serving.";
            case "Ginger"    -> "Slice, grate, or pound to a paste. Adds warmth to curries, teas, and marinades.";
            default -> "Best added towards the end of cooking to preserve aroma.";
        };
    }
}