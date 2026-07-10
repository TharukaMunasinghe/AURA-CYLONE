package com.auraceylon.auraceylon.service;

import com.auraceylon.auraceylon.entity.*;
import com.auraceylon.auraceylon.repository.BatchRepository;
import com.auraceylon.auraceylon.repository.OrderRepository;
import com.auraceylon.auraceylon.repository.ProductComplaintRepository;
import com.auraceylon.auraceylon.repository.ProductSubmissionRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import com.auraceylon.auraceylon.config.UploadPaths;

/**
 * Business logic for customer quality-complaint workflow.
 * All persistence goes through this service so admin analytics and
 * status transitions remain consistent.
 */
@Service
public class ComplaintService {

    private static final String SUBDIR = "complaints";

    private final ProductComplaintRepository complaintRepo;
    private final OrderRepository orderRepo;
    private final BatchRepository batchRepo;
    private final ProductSubmissionRepository submissionRepo;
    private final NotificationService notificationService;

    public ComplaintService(ProductComplaintRepository complaintRepo,
                            OrderRepository orderRepo,
                            BatchRepository batchRepo,
                            ProductSubmissionRepository submissionRepo,
                            NotificationService notificationService) {
        this.complaintRepo  = complaintRepo;
        this.orderRepo      = orderRepo;
        this.batchRepo      = batchRepo;
        this.submissionRepo = submissionRepo;
        this.notificationService = notificationService;
    }

    // ── Customer-facing ─────────────────────────────────────────────────
    public List<ProductComplaint> forCustomer(User customer) {
        return complaintRepo.findByCustomerOrderByCreatedAtDesc(customer);
    }

    public Optional<ProductComplaint> findById(Long id) {
        return complaintRepo.findByIdForAdmin(id);
    }

    public ProductComplaint submit(User customer,
                                   Long orderId,
                                   Long batchId,
                                   Long submissionId,
                                   String productNameSnapshot,
                                   ProductComplaint.Type type,
                                   String description,
                                   MultipartFile image) throws IOException {

        ProductComplaint c = new ProductComplaint();
        c.setCustomer(customer);
        c.setComplaintType(type);
        c.setDescription(description == null ? "" : description.trim());
        c.setStatus(ProductComplaint.Status.PENDING);

        if (orderId != null) {
            orderRepo.findById(orderId).ifPresent(c::setRelatedOrder);
        }
        if (batchId != null) {
            batchRepo.findById(batchId).ifPresent(b -> {
                c.setBatch(b);
                c.setBatchCodeSnapshot(b.getBatchCode());
                if (b.getSubmission() != null) {
                    c.setSubmission(b.getSubmission());
                    if (productNameSnapshot == null || productNameSnapshot.isBlank()) {
                        c.setProductNameSnapshot(b.getSubmission().getSpiceName());
                    }
                }
            });
        }
        // Fallback: when complaint is tied to an order but batchId was not sent
        // from the form, infer the batch from order items so admin screens can
        // still show a concrete batch code.
        if (c.getBatch() == null && orderId != null) {
            orderRepo.findById(orderId).ifPresent(order -> {
                Batch inferredBatch = inferBatchFromOrder(order, productNameSnapshot);
                if (inferredBatch != null) {
                    c.setBatch(inferredBatch);
                    c.setBatchCodeSnapshot(inferredBatch.getBatchCode());
                    if (inferredBatch.getSubmission() != null) {
                        c.setSubmission(inferredBatch.getSubmission());
                        if (c.getProductNameSnapshot() == null || c.getProductNameSnapshot().isBlank()) {
                            c.setProductNameSnapshot(inferredBatch.getSubmission().getSpiceName());
                        }
                    }
                }
            });
        }
        if (submissionId != null && c.getSubmission() == null) {
            submissionRepo.findById(submissionId).ifPresent(s -> {
                c.setSubmission(s);
                if (c.getProductNameSnapshot() == null) {
                    c.setProductNameSnapshot(s.getSpiceName());
                }
            });
        }
        if (productNameSnapshot != null && !productNameSnapshot.isBlank()
                && c.getProductNameSnapshot() == null) {
            c.setProductNameSnapshot(productNameSnapshot.trim());
        }

        if (image != null && !image.isEmpty()) {
            c.setImagePath(saveImage(image));
        }

        return complaintRepo.save(c);
    }

    private Batch inferBatchFromOrder(Order order, String productNameSnapshot) {
        if (order == null || order.getItems() == null || order.getItems().isEmpty()) {
            return null;
        }
        String wanted = productNameSnapshot == null ? null : productNameSnapshot.trim();

        // Exact/contains match against the order item's spice name first.
        if (wanted != null && !wanted.isBlank()) {
            for (OrderItem item : order.getItems()) {
                if (item == null || item.getBatch() == null || item.getBatch().getSubmission() == null) continue;
                String spice = item.getBatch().getSubmission().getSpiceName();
                if (spice == null) continue;
                String spiceNorm = spice.trim();
                String wantedNorm = wanted.trim();
                if (spiceNorm.equalsIgnoreCase(wantedNorm)
                        || spiceNorm.toLowerCase().contains(wantedNorm.toLowerCase())
                        || wantedNorm.toLowerCase().contains(spiceNorm.toLowerCase())) {
                    return item.getBatch();
                }
            }
        }

        // If order has exactly one item, use it as a deterministic fallback.
        if (order.getItems().size() == 1) {
            OrderItem only = order.getItems().get(0);
            return only != null ? only.getBatch() : null;
        }
        return null;
    }

    private String saveImage(MultipartFile file) throws IOException {
        Path dir = UploadPaths.staticUploadsRoot().resolve(SUBDIR).normalize();
        Files.createDirectories(dir);
        String safeBase = sanitizeUploadFilename(file.getOriginalFilename());
        String filename = UUID.randomUUID() + "_" + safeBase;
        Path target = dir.resolve(filename).normalize();
        if (!target.startsWith(dir)) {
            throw new IOException("Invalid upload path");
        }
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        }
        return "/uploads/" + SUBDIR + "/" + filename;
    }

    private static String sanitizeUploadFilename(String original) {
        if (original == null || original.isBlank()) return "image.bin";
        Path leaf = Paths.get(original).getFileName();
        String name = (leaf != null ? leaf.toString() : original).trim();
        if (name.isBlank()) return "image.bin";
        name = name.replaceAll("[^a-zA-Z0-9._\\-]", "_");
        return name.isBlank() ? "image.bin" : name;
    }

    // ── Admin-facing ────────────────────────────────────────────────────
    public List<ProductComplaint> all() {
        return complaintRepo.findAllForAdmin();
    }

    public List<ProductComplaint> byStatus(ProductComplaint.Status status) {
        return complaintRepo.findByStatusForAdmin(status);
    }

    public ProductComplaint respond(Long id,
                                    ProductComplaint.Status status,
                                    String response) {
        ProductComplaint c = complaintRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Complaint not found"));
        ProductComplaint.Status previous = c.getStatus();
        if (status != null) c.setStatus(status);
        if (response != null) c.setAdminResponse(response.trim());
        ProductComplaint saved = complaintRepo.save(c);

        // Only ping the customer when something actually changed on their
        // side (status or response text) so we don't spam their inbox.
        boolean statusChanged  = status != null && status != previous;
        boolean responseAdded  = response != null && !response.isBlank();
        if (statusChanged || responseAdded) {
            Notification.Type t = switch (saved.getStatus()) {
                case RESOLVED -> Notification.Type.SUCCESS;
                case REJECTED -> Notification.Type.WARNING;
                default       -> Notification.Type.INFO;
            };
            String productLabel = saved.getProductNameSnapshot() != null
                    ? saved.getProductNameSnapshot()
                    : "your complaint";
            notificationService.notify(saved.getCustomer(), t,
                    "Complaint update: " + productLabel,
                    "Your complaint #" + saved.getId() + " is now " + saved.getStatus().name() + "."
                            + (responseAdded ? " Admin response attached — tap to view." : ""),
                    "/customer/complaints/" + saved.getId());
        }
        return saved;
    }

    // ── Analytics ───────────────────────────────────────────────────────
    public long countPending()   { return complaintRepo.countByStatus(ProductComplaint.Status.PENDING); }
    public long countInReview()  { return complaintRepo.countByStatus(ProductComplaint.Status.IN_REVIEW); }
    public long countResolved()  { return complaintRepo.countByStatus(ProductComplaint.Status.RESOLVED); }
    public long countRejected()  { return complaintRepo.countByStatus(ProductComplaint.Status.REJECTED); }
    public long countByType(ProductComplaint.Type t) { return complaintRepo.countByComplaintType(t); }
    public long total()          { return complaintRepo.count(); }
}
