package com.auraceylon.auraceylon.controller;

import com.auraceylon.auraceylon.entity.Batch;
import com.auraceylon.auraceylon.entity.RecallNotice;
import com.auraceylon.auraceylon.entity.User;
import com.auraceylon.auraceylon.repository.UserRepository;
import com.auraceylon.auraceylon.service.BatchService;
import com.auraceylon.auraceylon.service.RecallNoticeService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * Admin-only page for creating + resolving product issue / recall notices.
 * Notices are attached to a specific Batch and surfaced on the public
 * trace pages.
 */
@Controller
@RequestMapping("/admin/recalls")
public class AdminRecallController {

    private final RecallNoticeService recallService;
    private final BatchService batchService;
    private final UserRepository userRepository;

    public AdminRecallController(RecallNoticeService recallService,
                                 BatchService batchService,
                                 UserRepository userRepository) {
        this.recallService = recallService;
        this.batchService = batchService;
        this.userRepository = userRepository;
    }

    @GetMapping
    public String list(Model model) {
        List<RecallNotice> notices = recallService.all();
        List<Batch> batches = batchService.getPublishedBatches();
        model.addAttribute("notices", notices);
        model.addAttribute("batches", batches);
        model.addAttribute("severities", RecallNotice.Severity.values());
        model.addAttribute("activeCount", recallService.countActive());
        return "admin/recalls";
    }

    @PostMapping("/create")
    public String create(Authentication auth,
                         @RequestParam String batchCode,
                         @RequestParam RecallNotice.Severity severity,
                         @RequestParam String title,
                         @RequestParam String message,
                         RedirectAttributes ra) {
        try {
            User admin = userRepository.findByEmail(auth.getName()).orElse(null);
            recallService.raiseByCode(batchCode, severity, title, message, admin);
            ra.addFlashAttribute("success", "Notice posted. It is now visible on the trace page.");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Could not post notice: " + e.getMessage());
        }
        return "redirect:/admin/recalls";
    }

    @PostMapping("/{id}/resolve")
    public String resolve(@PathVariable Long id, RedirectAttributes ra) {
        try {
            recallService.resolve(id);
            ra.addFlashAttribute("success", "Notice marked resolved.");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Could not resolve notice: " + e.getMessage());
        }
        return "redirect:/admin/recalls";
    }

    // Allow resolving from a direct URL as well (some browsers/extensions trigger GET).
    @GetMapping("/{id}/resolve")
    public String resolveGet(@PathVariable Long id, RedirectAttributes ra) {
        return resolve(id, ra);
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        try {
            recallService.delete(id);
            ra.addFlashAttribute("success", "Notice deleted.");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Could not delete: " + e.getMessage());
        }
        return "redirect:/admin/recalls";
    }

    // Allow deletion from a direct URL as well (so /admin/recalls/{id}/delete works in address bar).
    @GetMapping("/{id}/delete")
    public String deleteGet(@PathVariable Long id, RedirectAttributes ra) {
        return delete(id, ra);
    }
}
