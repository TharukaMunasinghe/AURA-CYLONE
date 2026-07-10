package com.auraceylon.auraceylon.service;

import com.auraceylon.auraceylon.entity.Batch;
import com.auraceylon.auraceylon.entity.Product;
import com.auraceylon.auraceylon.entity.ProductSubmission;
import com.auraceylon.auraceylon.entity.User;
import com.auraceylon.auraceylon.repository.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Removes rows left from old bundled demo seeds so QR codes and trace pages
 * no longer resolve to placeholder farmers, batches, or admin catalogue products.
 * Keeps {@code admin@auraceylon.com}. Customer-facing shop content that depended
 * only on those demo submissions disappears until you add real data again.
 */
@Service
public class DemoDataRemovalService {

    private static final Set<String> DEMO_EMAILS_LOWER = Set.of(
            "karunasena@farm.lk",
            "hemali@farm.lk",
            "sunil@farm.lk",
            "priya@farm.lk",
            "roshan@farm.lk",
            "anoma@farm.lk",
            "nimal@farm.lk",
            "kamal@gmail.com",
            "amara@gmail.com",
            "saman@gmail.com",
            "buyer@globalspice.com",
            "buyer@ceylonexp.com"
    );

    private static final Set<String> SEEDED_ADMIN_PRODUCT_NAMES_LOWER = Set.of(
            "black pepper", "cinnamon", "cardamom", "cloves", "turmeric", "chilli",
            "coriander", "cumin", "fennel", "fenugreek", "mustard", "ginger",
            "nutmeg", "mace", "lemongrass", "curry leaves", "pandan leaves"
    );

    private final UserRepository userRepository;
    private final BatchRepository batchRepository;
    private final OrderItemRepository orderItemRepository;
    private final RecallNoticeRepository recallNoticeRepository;
    private final ProductComplaintRepository productComplaintRepository;
    private final ProductReviewRepository productReviewRepository;
    private final ProductSubmissionRepository submissionRepository;
    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final BulkOrderRepository bulkOrderRepository;
    private final AdvertisementRepository advertisementRepository;
    private final NotificationRepository notificationRepository;
    private final MembershipRepository membershipRepository;
    private final AccountReactivationRequestRepository accountReactivationRequestRepository;
    private final FarmerProfileRepository farmerProfileRepository;
    private final ProductRepository productRepository;

    @PersistenceContext
    private EntityManager entityManager;

    public DemoDataRemovalService(
            UserRepository userRepository,
            BatchRepository batchRepository,
            OrderItemRepository orderItemRepository,
            RecallNoticeRepository recallNoticeRepository,
            ProductComplaintRepository productComplaintRepository,
            ProductReviewRepository productReviewRepository,
            ProductSubmissionRepository submissionRepository,
            OrderRepository orderRepository,
            PaymentRepository paymentRepository,
            BulkOrderRepository bulkOrderRepository,
            AdvertisementRepository advertisementRepository,
            NotificationRepository notificationRepository,
            MembershipRepository membershipRepository,
            AccountReactivationRequestRepository accountReactivationRequestRepository,
            FarmerProfileRepository farmerProfileRepository,
            ProductRepository productRepository) {
        this.userRepository = userRepository;
        this.batchRepository = batchRepository;
        this.orderItemRepository = orderItemRepository;
        this.recallNoticeRepository = recallNoticeRepository;
        this.productComplaintRepository = productComplaintRepository;
        this.productReviewRepository = productReviewRepository;
        this.submissionRepository = submissionRepository;
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
        this.bulkOrderRepository = bulkOrderRepository;
        this.advertisementRepository = advertisementRepository;
        this.notificationRepository = notificationRepository;
        this.membershipRepository = membershipRepository;
        this.accountReactivationRequestRepository = accountReactivationRequestRepository;
        this.farmerProfileRepository = farmerProfileRepository;
        this.productRepository = productRepository;
    }

    /** @return rough count of rows removed (batches in first pass + demo users + admin products deleted). */
    @Transactional
    public int removeLegacySeededDemo() {
        int legacyBatchCount = 0;
        int productsDeleted = 0;

        for (Batch b : List.copyOf(batchRepository.findAll())) {
            if (b.getBatchCode() == null || !isLegacySeededBatchCode(b.getBatchCode())) continue;
            deleteBatchGraph(b.getId());
            legacyBatchCount++;
        }

        List<User> demoUsers = userRepository.findAll().stream()
                .filter(u -> u.getEmail() != null && isDemoUserEmail(u.getEmail()))
                .filter(u -> u.getRole() != User.Role.ADMIN)
                .collect(Collectors.toList());
        int demoUserCount = demoUsers.size();

        for (User u : demoUsers) {
            if (u.getRole() == User.Role.FARMER) {
                for (ProductSubmission s : List.copyOf(submissionRepository.findByFarmerOrderByCreatedAtDesc(u))) {
                    for (Batch b : List.copyOf(batchRepository.findBySubmission_Id(s.getId()))) {
                        deleteBatchGraph(b.getId());
                    }
                    productComplaintRepository.deleteBySubmission_Id(s.getId());
                    productReviewRepository.deleteBySubmission_Id(s.getId());
                    submissionRepository.deleteById(s.getId());
                }
                farmerProfileRepository.deleteByUser_Id(u.getId());
            }

            productComplaintRepository.deleteByCustomer_Id(u.getId());
            productReviewRepository.deleteByCustomer_Id(u.getId());
            paymentRepository.deleteByUser_Id(u.getId());

            // Orders hold a FK to users; clear order_items first, then orders.
            orderItemRepository.hardDeleteByCustomerId(u.getId());
            orderRepository.hardDeleteByCustomerId(u.getId());
            entityManager.flush();

            bulkOrderRepository.deleteByBuyer_Id(u.getId());
            advertisementRepository.deleteByUser_Id(u.getId());
            notificationRepository.deleteByUser_Id(u.getId());
            membershipRepository.deleteByUser_Id(u.getId());
            accountReactivationRequestRepository.deleteByUser_Id(u.getId());

            userRepository.deleteById(u.getId());
        }

        for (Product p : List.copyOf(productRepository.findAll())) {
            String n = p.getName();
            if (n == null) continue;
            if (n.contains("\u00B7") || shouldRemoveAdminCatalogueProduct(n)) {
                productRepository.delete(p);
                productsDeleted++;
            }
        }

        return legacyBatchCount + demoUserCount + productsDeleted;
    }

    private void deleteBatchGraph(Long batchId) {
        // Use explicit JPQL deletes so MySQL FK constraints are satisfied
        // even when legacy rows exist in unexpected states.
        recallNoticeRepository.hardDeleteByBatchId(batchId);
        productComplaintRepository.hardDeleteByBatchId(batchId);
        orderItemRepository.hardDeleteByBatchId(batchId);
        entityManager.flush();
        batchRepository.deleteById(batchId);
    }

    private static boolean isLegacySeededBatchCode(String code) {
        String c = code.trim();
        if (c.regionMatches(true, 0, "BATCH-DEMO-", 0, "BATCH-DEMO-".length())) {
            return true;
        }
        for (int i = 1; i <= 15; i++) {
            if (c.equalsIgnoreCase(String.format(Locale.ROOT, "BATCH-2026-%03d", i))) {
                return true;
            }
        }
        return false;
    }

    private static boolean isDemoUserEmail(String email) {
        String e = email.trim().toLowerCase(Locale.ROOT);
        if (e.endsWith("@demo.auraceylon")) return true;
        return DEMO_EMAILS_LOWER.contains(e);
    }

    private static boolean shouldRemoveAdminCatalogueProduct(String name) {
        return SEEDED_ADMIN_PRODUCT_NAMES_LOWER.contains(name.trim().toLowerCase(Locale.ROOT));
    }
}
