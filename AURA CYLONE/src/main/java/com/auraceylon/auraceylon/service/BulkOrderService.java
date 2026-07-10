package com.auraceylon.auraceylon.service;

import com.auraceylon.auraceylon.entity.BulkOrder;
import com.auraceylon.auraceylon.entity.User;
import com.auraceylon.auraceylon.repository.BulkOrderRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Handles the lifecycle of BULK_BUYER purchase requests:
 * buyer submits → admin reviews → admin quotes/approves/rejects → optional fulfilment.
 */
@Service
public class BulkOrderService {

    private final BulkOrderRepository bulkOrderRepository;
    private final NotificationService notificationService;

    public BulkOrderService(BulkOrderRepository bulkOrderRepository,
                            NotificationService notificationService) {
        this.bulkOrderRepository = bulkOrderRepository;
        this.notificationService = notificationService;
    }

    // ── BUYER SIDE ──────────────────────────────────────────────

    public BulkOrder submitRequest(BulkOrder request) {
        // Force initial status — never trust client-supplied value
        request.setStatus(BulkOrder.Status.PENDING);
        return bulkOrderRepository.save(request);
    }

    public List<BulkOrder> getRequestsByBuyer(User buyer) {
        return bulkOrderRepository.findByBuyerOrderByCreatedAtDesc(buyer);
    }

    public long countRequestsByBuyer(User buyer) {
        return bulkOrderRepository.countByBuyer(buyer);
    }

    // Buyer cancels their own pending request
    public void cancelRequest(Long id, User buyer) {
        bulkOrderRepository.findById(id).ifPresent(req -> {
            // Security: only the owner may cancel, and only if still pending
            if (!req.getBuyer().getId().equals(buyer.getId())) return;
            if (req.getStatus() != BulkOrder.Status.PENDING
                    && req.getStatus() != BulkOrder.Status.REVIEWING) return;
            req.setStatus(BulkOrder.Status.CANCELLED);
            bulkOrderRepository.save(req);
        });
    }

    // ── ADMIN SIDE ──────────────────────────────────────────────

    public List<BulkOrder> getAllRequests() {
        return bulkOrderRepository.findAllByOrderByCreatedAtDesc();
    }

    public List<BulkOrder> getPendingRequests() {
        return bulkOrderRepository.findByStatusOrderByCreatedAtDesc(BulkOrder.Status.PENDING);
    }

    public Optional<BulkOrder> getById(Long id) {
        return bulkOrderRepository.findById(id);
    }

    public long countPending() {
        return bulkOrderRepository.countByStatus(BulkOrder.Status.PENDING);
    }

    public long countApproved() {
        return bulkOrderRepository.countByStatus(BulkOrder.Status.APPROVED);
    }

    // Admin responds with a quoted price + approves the request
    public void approveRequest(Long id, String response, java.math.BigDecimal quotedPrice) {
        bulkOrderRepository.findById(id).ifPresent(req -> {
            req.setStatus(BulkOrder.Status.APPROVED);
            req.setAdminResponse(response);
            req.setQuotedPricePerKg(quotedPrice);
            req.setReviewedAt(LocalDateTime.now());
            bulkOrderRepository.save(req);

            notificationService.success(req.getBuyer(),
                    "Bulk request approved: " + req.getProductInterest(),
                    "Quoted price: LKR " + (quotedPrice != null ? quotedPrice : "—") + "/kg. "
                            + (response == null || response.isBlank() ? "" : "Note: " + response),
                    "/b2b/my-requests");
        });
    }

    // Admin rejects the request with a reason
    public void rejectRequest(Long id, String reason) {
        bulkOrderRepository.findById(id).ifPresent(req -> {
            req.setStatus(BulkOrder.Status.REJECTED);
            req.setAdminResponse(reason);
            req.setReviewedAt(LocalDateTime.now());
            bulkOrderRepository.save(req);

            notificationService.warning(req.getBuyer(),
                    "Bulk request declined: " + req.getProductInterest(),
                    "Reason: " + (reason == null || reason.isBlank() ? "—" : reason),
                    "/b2b/my-requests");
        });
    }

    // Admin marks approved request as fulfilled
    public void markFulfilled(Long id) {
        bulkOrderRepository.findById(id).ifPresent(req -> {
            if (req.getStatus() == BulkOrder.Status.APPROVED) {
                req.setStatus(BulkOrder.Status.FULFILLED);
                bulkOrderRepository.save(req);

                notificationService.info(req.getBuyer(),
                        "Bulk order fulfilled: " + req.getProductInterest(),
                        "Your bulk order has been marked as fulfilled. Thank you for buying with Aura Ceylon.",
                        "/b2b/my-requests");
            }
        });
    }
}
