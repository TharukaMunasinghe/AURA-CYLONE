package com.auraceylon.auraceylon.service;

import com.auraceylon.auraceylon.entity.Batch;
import com.auraceylon.auraceylon.entity.Notification;
import com.auraceylon.auraceylon.entity.RecallNotice;
import com.auraceylon.auraceylon.entity.User;
import com.auraceylon.auraceylon.repository.BatchRepository;
import com.auraceylon.auraceylon.repository.ProductComplaintRepository;
import com.auraceylon.auraceylon.repository.RecallNoticeRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Admin-managed product-issue notices against specific batches.
 * The public trace pages surface the most recent active notice so
 * customers are transparently warned about affected batches.
 */
@Service
public class RecallNoticeService {

    private final RecallNoticeRepository recallRepo;
    private final BatchRepository batchRepo;
    private final NotificationService notificationService;
    private final ProductComplaintRepository complaintRepo;

    public RecallNoticeService(RecallNoticeRepository recallRepo,
                               BatchRepository batchRepo,
                               NotificationService notificationService,
                               ProductComplaintRepository complaintRepo) {
        this.recallRepo = recallRepo;
        this.batchRepo = batchRepo;
        this.notificationService = notificationService;
        this.complaintRepo = complaintRepo;
    }

    public RecallNotice raise(Long batchId,
                              RecallNotice.Severity severity,
                              String title,
                              String message,
                              User createdBy) {
        Batch batch = batchRepo.findByIdWithSubmissionFarmer(batchId)
                .orElseThrow(() -> new IllegalArgumentException("Batch not found"));
        RecallNotice notice = new RecallNotice();
        notice.setBatch(batch);
        notice.setSeverity(severity == null ? RecallNotice.Severity.NOTICE : severity);
        notice.setTitle(title);
        notice.setMessage(message);
        notice.setCreatedBy(createdBy);
        notice.setActive(true);
        RecallNotice saved = recallRepo.save(notice);

        // Notify the relevant farmer (owner of the batch submission)
        User farmer = (batch.getSubmission() != null) ? batch.getSubmission().getFarmer() : null;
        if (farmer != null) {
            Notification.Type type = switch (saved.getSeverity()) {
                case RECALL -> Notification.Type.ERROR;
                case WARNING -> Notification.Type.WARNING;
                default -> Notification.Type.INFO;
            };
            String t = "Product issue notice posted (" + saved.getSeverity() + ")";

            // Build a full report with related customer complaints
            StringBuilder report = new StringBuilder();
            report.append("Batch: ").append(batch.getBatchCode()).append("\n");
            report.append("Severity: ").append(saved.getSeverity()).append("\n");
            report.append("Title: ").append(saved.getTitle()).append("\n\n");
            report.append(saved.getMessage()).append("\n\n");

            long complaintCount = 0;
            try { complaintCount = complaintRepo.countByBatch_Id(batch.getId()); } catch (Exception ignored) {}
            report.append("Customer complaint report:\n");
            report.append("- Total complaints for this batch: ").append(complaintCount).append("\n");

            try {
                var latest = complaintRepo.findByBatch_IdOrderByCreatedAtDesc(
                        batch.getId(), PageRequest.of(0, 3));
                if (latest.isEmpty()) {
                    report.append("- Latest complaints: none\n");
                } else {
                    report.append("- Latest complaints:\n");
                    for (var c : latest) {
                        String desc = c.getDescription() == null ? "" : c.getDescription().trim();
                        if (desc.length() > 180) desc = desc.substring(0, 180) + "…";
                        report.append("  • ")
                                .append(c.getTypeLabel())
                                .append(" (").append(c.getStatus()).append(")")
                                .append(c.getCreatedAt() != null ? " — " + c.getCreatedAt() : "")
                                .append("\n")
                                .append("    ").append(desc.isBlank() ? "—" : desc)
                                .append("\n");
                    }
                }
            } catch (Exception ignored) {
                report.append("- Latest complaints: unavailable\n");
            }

            report.append("\nView batch trace notice: /trace/").append(batch.getBatchCode());

            notificationService.notify(farmer, type, t, report.toString(), "/farmer/issue-report/" + saved.getId());
        }

        return saved;
    }

    public RecallNotice raiseByCode(String batchCode,
                                    RecallNotice.Severity severity,
                                    String title,
                                    String message,
                                    User createdBy) {
        if (batchCode == null || batchCode.isBlank()) {
            throw new IllegalArgumentException("Batch code is required");
        }
        Batch batch = batchRepo.findByBatchCodeWithSubmissionFarmer(batchCode.trim())
                .orElseThrow(() -> new IllegalArgumentException("Batch not found: " + batchCode));
        return raise(batch.getId(), severity, title, message, createdBy);
    }

    public RecallNotice resolve(Long id) {
        RecallNotice n = recallRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Notice not found"));
        n.setActive(false);
        n.setResolvedAt(LocalDateTime.now());
        return recallRepo.save(n);
    }

    public void delete(Long id) { recallRepo.deleteById(id); }

    public List<RecallNotice> all() { return recallRepo.findAllWithBatchOrderByCreatedAtDesc(); }

    public List<RecallNotice> active() { return recallRepo.findActiveWithBatchOrderByCreatedAtDesc(); }

    public Optional<RecallNotice> activeForBatch(Batch batch) {
        if (batch == null) return Optional.empty();
        return recallRepo.findFirstActiveForBatchWithBatch(batch);
    }

    public long countActive() { return recallRepo.countByActiveTrue(); }

    public Optional<RecallNotice> getForFarmerReport(Long noticeId, User farmer) {
        if (noticeId == null || farmer == null) return Optional.empty();
        return recallRepo.findByIdWithBatchSubmissionFarmer(noticeId)
                .filter(n -> n.getBatch() != null
                        && n.getBatch().getSubmission() != null
                        && n.getBatch().getSubmission().getFarmer() != null
                        && n.getBatch().getSubmission().getFarmer().getId() != null
                        && n.getBatch().getSubmission().getFarmer().getId().equals(farmer.getId()));
    }
}
