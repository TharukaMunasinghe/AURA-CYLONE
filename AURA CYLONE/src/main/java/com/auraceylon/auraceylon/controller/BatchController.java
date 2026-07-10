package com.auraceylon.auraceylon.controller;

import com.auraceylon.auraceylon.entity.Batch;
import com.auraceylon.auraceylon.service.BatchService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

@Controller
@RequestMapping("/admin/batches")
public class BatchController {

    @Autowired private BatchService batchService;

    // ── LIST ──
    @GetMapping
    public String batchList(Model model) {
        model.addAttribute("batches", batchService.getAllBatches());
        return "admin/batches";
    }

    // ── CREATE FORM ──
    @GetMapping("/create")
    public String createForm(Model model) {
        model.addAttribute("submissions", batchService.getApprovedSubmissions());
        return "admin/batch-create";
    }

    // ── PROCESS CREATE ──
    @PostMapping("/create")
    public String createBatch(
            @RequestParam Long submissionId,
            @RequestParam BigDecimal processingCost,
            @RequestParam BigDecimal packagingCost,
            @RequestParam BigDecimal sellingPricePerKg,
            @RequestParam(defaultValue = "40") int pct100g,
            @RequestParam(defaultValue = "40") int pct250g,
            @RequestParam(defaultValue = "20") int pct500g,
            @RequestParam(required = false) String labResults,
            @RequestParam(required = false) String notes) {

        Batch batch = batchService.createBatch(
                submissionId, processingCost, packagingCost,
                sellingPricePerKg, pct100g, pct250g, pct500g,
                labResults, notes);

        return "redirect:/admin/batches/" + batch.getId() + "?created=true";
    }

    // ── DETAIL ──
    @GetMapping("/{id}")
    public String batchDetail(@PathVariable Long id, Model model) {
        Batch batch = batchService.getById(id)
                .orElseThrow(() -> new RuntimeException("Batch not found"));
        model.addAttribute("batch", batch);
        model.addAttribute("remaining", batchService.remainingSachets(batch));
        return "admin/batch-detail";
    }

    // ── ADMIN: ARCHIVE / UNARCHIVE ──
    // Archiving hides the batch from the public shop. Unarchiving recomputes
    // status from current stock, so a previously archived batch with live
    // inventory snaps back to AVAILABLE / LOW_STOCK automatically.
    @PostMapping("/{id}/archive")
    public String archiveBatch(@PathVariable Long id, RedirectAttributes ra) {
        batchService.archive(id);
        ra.addFlashAttribute("success", "Batch archived and removed from the shop.");
        return "redirect:/admin/batches";
    }

    @PostMapping("/{id}/unarchive")
    public String unarchiveBatch(@PathVariable Long id, RedirectAttributes ra) {
        batchService.unarchive(id);
        ra.addFlashAttribute("success", "Batch restored to the shop.");
        return "redirect:/admin/batches";
    }
}