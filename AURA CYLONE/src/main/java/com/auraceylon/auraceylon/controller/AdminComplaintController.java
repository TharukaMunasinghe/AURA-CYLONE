package com.auraceylon.auraceylon.controller;

import com.auraceylon.auraceylon.entity.ProductComplaint;
import com.auraceylon.auraceylon.service.ComplaintService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Map;

/**
 * Admin dashboard for triaging customer quality complaints + simple
 * analytics. Secured via /admin/** → ROLE_ADMIN in SecurityConfig.
 */
@Controller
@RequestMapping("/admin/complaints")
public class AdminComplaintController {

    private final ComplaintService complaintService;

    public AdminComplaintController(ComplaintService complaintService) {
        this.complaintService = complaintService;
    }

    @GetMapping
    public String list(@RequestParam(required = false) String status, Model model) {
        List<ProductComplaint> complaints;
        ProductComplaint.Status selectedStatus = null;
        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            try {
                selectedStatus = ProductComplaint.Status.valueOf(status.toUpperCase());
                complaints = complaintService.byStatus(selectedStatus);
            } catch (IllegalArgumentException e) {
                complaints = complaintService.all();
            }
        } else {
            complaints = complaintService.all();
        }

        model.addAttribute("complaints", complaints);
        model.addAttribute("selectedStatus",
                selectedStatus == null ? "ALL" : selectedStatus.name());
        model.addAttribute("total",      complaintService.total());
        model.addAttribute("pending",    complaintService.countPending());
        model.addAttribute("inReview",   complaintService.countInReview());
        model.addAttribute("resolved",   complaintService.countResolved());
        model.addAttribute("rejected",   complaintService.countRejected());
        model.addAttribute("typeCounts", buildTypeCounts());
        return "admin/complaints";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model, RedirectAttributes ra) {
        ProductComplaint c = complaintService.findById(id).orElse(null);
        if (c == null) {
            ra.addFlashAttribute("error", "Complaint not found.");
            return "redirect:/admin/complaints";
        }
        model.addAttribute("complaint", c);
        return "admin/complaint-detail";
    }

    @PostMapping("/{id}/respond")
    public String respond(@PathVariable Long id,
                          @RequestParam("status") ProductComplaint.Status status,
                          @RequestParam(value = "response", required = false) String response,
                          RedirectAttributes ra) {
        try {
            complaintService.respond(id, status, response);
            ra.addFlashAttribute("success", "Complaint updated.");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Could not update complaint: " + e.getMessage());
        }
        return "redirect:/admin/complaints/" + id;
    }

    // ── Analytics view ────────────────────────────────────────────────
    @GetMapping("/analytics")
    public String analytics(Model model) {
        model.addAttribute("total",      complaintService.total());
        model.addAttribute("pending",    complaintService.countPending());
        model.addAttribute("inReview",   complaintService.countInReview());
        model.addAttribute("resolved",   complaintService.countResolved());
        model.addAttribute("rejected",   complaintService.countRejected());
        model.addAttribute("typeCounts", buildTypeCounts());
        model.addAttribute("allComplaints", complaintService.all());
        return "admin/issue-monitoring";
    }

    private Map<ProductComplaint.Type, Long> buildTypeCounts() {
        return java.util.Arrays.stream(ProductComplaint.Type.values())
                .collect(java.util.stream.Collectors.toMap(
                        t -> t,
                        complaintService::countByType,
                        (a, b) -> a,
                        java.util.LinkedHashMap::new));
    }
}
