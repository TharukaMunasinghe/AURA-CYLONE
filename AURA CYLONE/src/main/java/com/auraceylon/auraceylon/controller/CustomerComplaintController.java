package com.auraceylon.auraceylon.controller;

import com.auraceylon.auraceylon.entity.Order;
import com.auraceylon.auraceylon.entity.ProductComplaint;
import com.auraceylon.auraceylon.entity.User;
import com.auraceylon.auraceylon.repository.UserRepository;
import com.auraceylon.auraceylon.service.ComplaintService;
import com.auraceylon.auraceylon.service.OrderService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * Customer-facing endpoints for raising and viewing product quality
 * complaints. Mounted under /customer/complaints — secured to role CUSTOMER
 * via SecurityConfig.
 */
@Controller
@RequestMapping("/customer/complaints")
public class CustomerComplaintController {

    private final ComplaintService complaintService;
    private final OrderService orderService;
    private final UserRepository userRepository;

    public CustomerComplaintController(ComplaintService complaintService,
                                       OrderService orderService,
                                       UserRepository userRepository) {
        this.complaintService = complaintService;
        this.orderService = orderService;
        this.userRepository = userRepository;
    }

    private User current(Authentication auth) {
        return userRepository.findByEmail(auth.getName()).orElseThrow();
    }

    // ── LIST: customer's own complaints ───────────────────────────────
    @GetMapping
    public String list(Authentication auth, Model model) {
        User customer = current(auth);
        List<ProductComplaint> complaints = complaintService.forCustomer(customer);
        model.addAttribute("customer", customer);
        model.addAttribute("complaints", complaints);
        model.addAttribute("pendingCount",
                complaints.stream().filter(c -> c.getStatus() == ProductComplaint.Status.PENDING).count());
        model.addAttribute("resolvedCount",
                complaints.stream().filter(c -> c.getStatus() == ProductComplaint.Status.RESOLVED).count());
        return "customer/complaints";
    }

    // ── NEW form ──────────────────────────────────────────────────────
    @GetMapping("/new")
    public String newForm(Authentication auth,
                          @RequestParam(required = false) Long orderId,
                          @RequestParam(required = false) Long batchId,
                          @RequestParam(required = false) String productName,
                          Model model) {
        User customer = current(auth);
        List<Order> orders = orderService.getOrdersByCustomer(customer);
        model.addAttribute("customer", customer);
        model.addAttribute("orders", orders);
        model.addAttribute("selectedOrderId", orderId);
        model.addAttribute("selectedBatchId", batchId);
        model.addAttribute("productName", productName);
        model.addAttribute("types", ProductComplaint.Type.values());
        return "customer/complaint-form";
    }

    // ── SUBMIT ────────────────────────────────────────────────────────
    @PostMapping("/submit")
    public String submit(Authentication auth,
                         @RequestParam(required = false) Long orderId,
                         @RequestParam(required = false) Long batchId,
                         @RequestParam(required = false) Long submissionId,
                         @RequestParam(required = false) String productName,
                         @RequestParam("complaintType") ProductComplaint.Type type,
                         @RequestParam("description") String description,
                         @RequestParam(value = "image", required = false) MultipartFile image,
                         RedirectAttributes ra) {

        try {
            User customer = current(auth);
            if (description == null || description.trim().length() < 10) {
                ra.addFlashAttribute("error",
                        "Please describe the issue in at least 10 characters so we can help you.");
                return "redirect:/customer/complaints/new";
            }
            complaintService.submit(customer, orderId, batchId, submissionId,
                    productName, type, description, image);
            ra.addFlashAttribute("success",
                    "Your complaint has been submitted. Our team will review it shortly.");
        } catch (Exception e) {
            ra.addFlashAttribute("error",
                    "Could not submit complaint: " + e.getMessage());
            return "redirect:/customer/complaints/new";
        }
        return "redirect:/customer/complaints";
    }

    // ── DETAIL ────────────────────────────────────────────────────────
    @GetMapping("/{id}")
    public String detail(Authentication auth, @PathVariable Long id, Model model) {
        User customer = current(auth);
        ProductComplaint c = complaintService.findById(id)
                .filter(x -> x.getCustomer().getId().equals(customer.getId()))
                .orElse(null);
        if (c == null) return "redirect:/customer/complaints";
        model.addAttribute("complaint", c);
        return "customer/complaint-detail";
    }
}
