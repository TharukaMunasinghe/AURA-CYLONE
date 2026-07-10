package com.auraceylon.auraceylon.controller;

import com.auraceylon.auraceylon.service.BulkOrderService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

/**
 * Admin review workflow for bulk buyer requests.
 * Routes live under /admin/bulk-orders and are protected by SecurityConfig's /admin/** rule.
 */
@Controller
@RequestMapping("/admin/bulk-orders")
public class AdminBulkOrderController {

    private final BulkOrderService bulkOrderService;

    public AdminBulkOrderController(BulkOrderService bulkOrderService) {
        this.bulkOrderService = bulkOrderService;
    }

    @GetMapping
    public String listAll(Model model) {
        model.addAttribute("requests",     bulkOrderService.getAllRequests());
        model.addAttribute("pendingCount", bulkOrderService.countPending());
        model.addAttribute("approvedCount", bulkOrderService.countApproved());
        return "admin/bulk-orders";
    }

    @PostMapping("/{id}/approve")
    public String approve(@PathVariable Long id,
                          @RequestParam String adminResponse,
                          @RequestParam BigDecimal quotedPrice,
                          RedirectAttributes ra) {
        bulkOrderService.approveRequest(id, adminResponse, quotedPrice);
        ra.addFlashAttribute("success", "Bulk order approved and quote sent to buyer.");
        return "redirect:/admin/bulk-orders";
    }

    @PostMapping("/{id}/reject")
    public String reject(@PathVariable Long id,
                         @RequestParam String reason,
                         RedirectAttributes ra) {
        bulkOrderService.rejectRequest(id, reason);
        ra.addFlashAttribute("success", "Bulk order rejected with reason.");
        return "redirect:/admin/bulk-orders";
    }

    @PostMapping("/{id}/fulfill")
    public String fulfill(@PathVariable Long id, RedirectAttributes ra) {
        bulkOrderService.markFulfilled(id);
        ra.addFlashAttribute("success", "Bulk order marked as fulfilled.");
        return "redirect:/admin/bulk-orders";
    }
}
