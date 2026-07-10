package com.auraceylon.auraceylon.controller;

import com.auraceylon.auraceylon.entity.BulkOrder;
import com.auraceylon.auraceylon.entity.User;
import com.auraceylon.auraceylon.repository.UserRepository;
import com.auraceylon.auraceylon.service.BulkOrderService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;

/**
 * Bulk buyer portal. All routes live under /b2b/** and require the BULK_BUYER role
 * (enforced by SecurityConfig).
 */
@Controller
@RequestMapping("/b2b")
public class BulkBuyerController {

    private final BulkOrderService bulkOrderService;
    private final UserRepository userRepository;

    public BulkBuyerController(BulkOrderService bulkOrderService,
                               UserRepository userRepository) {
        this.bulkOrderService = bulkOrderService;
        this.userRepository = userRepository;
    }

    private User currentUser(Authentication auth) {
        return userRepository.findByEmail(auth.getName()).orElseThrow();
    }

    // ── DASHBOARD ──
    @GetMapping("/dashboard")
    public String dashboard(Authentication auth, Model model) {
        User user = currentUser(auth);
        List<BulkOrder> myRequests = bulkOrderService.getRequestsByBuyer(user);

        long pending  = myRequests.stream()
                .filter(r -> r.getStatus() == BulkOrder.Status.PENDING).count();
        long approved = myRequests.stream()
                .filter(r -> r.getStatus() == BulkOrder.Status.APPROVED
                        || r.getStatus() == BulkOrder.Status.FULFILLED).count();
        long rejected = myRequests.stream()
                .filter(r -> r.getStatus() == BulkOrder.Status.REJECTED).count();

        model.addAttribute("user",        user);
        model.addAttribute("requests",    myRequests);
        model.addAttribute("totalCount",  myRequests.size());
        model.addAttribute("pendingCount",  pending);
        model.addAttribute("approvedCount", approved);
        model.addAttribute("rejectedCount", rejected);
        return "b2b/dashboard";
    }

    // ── NEW REQUEST FORM ──
    @GetMapping("/requests/new")
    public String newRequestForm() {
        return "b2b/create-request";
    }

    // ── SUBMIT NEW REQUEST ──
    @PostMapping("/requests/new")
    public String submitRequest(
            Authentication auth,
            @RequestParam String productInterest,
            @RequestParam Integer quantityRequired,
            @RequestParam BigDecimal targetPricePerKg,
            @RequestParam(required = false) String preferredRegion,
            @RequestParam(required = false) String companyName,
            @RequestParam(required = false) String contactPhone,
            @RequestParam(required = false) String deliveryAddress,
            @RequestParam(required = false) String notes,
            RedirectAttributes ra) {

        User buyer = currentUser(auth);

        BulkOrder req = new BulkOrder();
        req.setBuyer(buyer);
        req.setProductInterest(productInterest);
        req.setQuantityRequired(quantityRequired);
        req.setTargetPricePerKg(targetPricePerKg);
        req.setPreferredRegion(preferredRegion);
        req.setCompanyName(companyName);
        req.setContactPhone(contactPhone);
        req.setDeliveryAddress(deliveryAddress);
        req.setNotes(notes);

        bulkOrderService.submitRequest(req);

        ra.addFlashAttribute("success",
                "Bulk order request submitted. Our team will respond within 2 business days.");
        return "redirect:/b2b/requests";
    }

    // ── MY REQUESTS ──
    @GetMapping("/requests")
    public String myRequests(Authentication auth, Model model) {
        User buyer = currentUser(auth);
        model.addAttribute("requests", bulkOrderService.getRequestsByBuyer(buyer));
        return "b2b/my-requests";
    }

    // ── CANCEL A PENDING REQUEST ──
    @PostMapping("/requests/{id}/cancel")
    public String cancelRequest(@PathVariable Long id,
                                Authentication auth,
                                RedirectAttributes ra) {
        bulkOrderService.cancelRequest(id, currentUser(auth));
        ra.addFlashAttribute("success", "Request cancelled.");
        return "redirect:/b2b/requests";
    }
}
