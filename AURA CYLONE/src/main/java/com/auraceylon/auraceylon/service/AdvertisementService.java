package com.auraceylon.auraceylon.service;

import com.auraceylon.auraceylon.config.UploadPaths;
import com.auraceylon.auraceylon.entity.Advertisement;
import com.auraceylon.auraceylon.entity.User;
import com.auraceylon.auraceylon.repository.AdvertisementRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class AdvertisementService {

    @Autowired private AdvertisementRepository adRepository;
    @Autowired private NotificationService notificationService;

    // ── USER: Submit a new advertisement ──
    // Ads start as PENDING until admin reviews/approves.
    public Advertisement submitAd(Advertisement ad) {
        ad.setStatus(Advertisement.Status.PENDING);
        // Dates are set on approval.
        ad.setStartDate(null);
        ad.setEndDate(null);
        Advertisement saved = adRepository.save(ad);
        // Hard safeguard: if anything mutated the status/dates during persistence,
        // force it back to pending review. Only admin approval should publish ads.
        if (saved.getStatus() != Advertisement.Status.PENDING
                || saved.getStartDate() != null
                || saved.getEndDate() != null) {
            saved.setStatus(Advertisement.Status.PENDING);
            saved.setStartDate(null);
            saved.setEndDate(null);
            saved = adRepository.save(saved);
        }
        return saved;
    }

    // ── USER: Get their own ads ──
    public List<Advertisement> getAdsByUser(User user) {
        // Show pending review items first so farmers immediately see what needs admin action.
        return adRepository.findByUserOrderByCreatedAtDesc(user).stream()
                .sorted((a, b) -> {
                    int ap = a != null && a.getStatus() == Advertisement.Status.PENDING ? 0 : 1;
                    int bp = b != null && b.getStatus() == Advertisement.Status.PENDING ? 0 : 1;
                    if (ap != bp) return Integer.compare(ap, bp);
                    // Fall back to createdAt desc (null-safe)
                    var at = a != null ? a.getCreatedAt() : null;
                    var bt = b != null ? b.getCreatedAt() : null;
                    if (at == null && bt == null) return 0;
                    if (at == null) return 1;
                    if (bt == null) return -1;
                    return bt.compareTo(at);
                })
                .toList();
    }

    // ── ADMIN: Get all ads ──
    public List<Advertisement> getAllAds() {
        return adRepository.findAllByOrderByCreatedAtDesc();
    }

    // ── ADMIN: Get pending ads only ──
    public List<Advertisement> getPendingAds() {
        return adRepository.findByStatusOrderByCreatedAtDesc(
                Advertisement.Status.PENDING);
    }

    // ── ADMIN: Approve an ad ──
    // Sets start and end dates based on duration selected
    public void approveAd(Long adId) {
        adRepository.findById(adId).ifPresent(ad -> {
            // Only approve items that are currently pending review
            if (ad.getStatus() != Advertisement.Status.PENDING) return;
            ad.setStatus(Advertisement.Status.APPROVED);
            // Ad starts today and runs for the selected duration
            ad.setStartDate(LocalDate.now());
            ad.setEndDate(LocalDate.now().plusDays(
                    ad.getDuration() != null ? ad.getDuration().getDays() : 7));
            adRepository.save(ad);

            notificationService.success(ad.getUser(),
                    "Ad approved: " + ad.getTitle(),
                    "Your advertisement is live from " + ad.getStartDate()
                            + " until " + ad.getEndDate() + ".",
                    "/ads/my-ads");
        });
    }

    // ── ADMIN: Reject an ad with a reason ──
    public void rejectAd(Long adId, String reason) {
        adRepository.findById(adId).ifPresent(ad -> {
            ad.setStatus(Advertisement.Status.REJECTED);
            ad.setAdminNotes(reason);
            adRepository.save(ad);

            String note = (reason == null || reason.isBlank())
                    ? "Please review your ad content and resubmit."
                    : reason;
            notificationService.warning(ad.getUser(),
                    "Ad not approved: " + ad.getTitle(),
                    "Your advertisement was not approved. Reason: " + note,
                    "/ads/my-ads");
        });
    }

    // ── ADMIN: Suspend an active ad ──
    public void suspendAd(Long adId) {
        adRepository.findById(adId).ifPresent(ad -> {
            ad.setStatus(Advertisement.Status.SUSPENDED);
            adRepository.save(ad);

            notificationService.warning(ad.getUser(),
                    "Ad suspended: " + ad.getTitle(),
                    "Your advertisement has been suspended by an administrator. "
                            + "Contact support if you believe this was in error.",
                    "/ads/my-ads");
        });
    }

    // ── SHOP: Get currently active ads for pop-up display ──
    public List<Advertisement> getActiveAds() {
        List<Advertisement> active = adRepository.findActiveAds(Advertisement.Status.APPROVED, LocalDate.now());
        // Never show sponsored UI if the banner asset is missing/broken — avoids empty popups
        // with broken-image icons when DB paths are stale after storage changes.
        return active.stream().filter(this::hasRenderableBanner).toList();
    }

    private boolean hasRenderableBanner(Advertisement ad) {
        if (ad == null) return false;
        String url = ad.getBannerUrl();
        if (url == null || url.isBlank()) return false;

        String u = url.trim();
        // Allow absolute URLs as-is (we can't reliably existence-check remote assets here)
        if (u.startsWith("http://") || u.startsWith("https://")) return true;

        if (!u.startsWith("/uploads/")) return false;

        try {
            Path root = UploadPaths.staticUploadsRoot().normalize();
            String relative = u.substring("/uploads/".length());
            if (relative.isBlank()) return false;
            Path file = root.resolve(relative).normalize();
            if (!file.startsWith(root)) return false;
            return Files.isRegularFile(file);
        } catch (Exception ignored) {
            return false;
        }
    }

    public Optional<Advertisement> getById(Long id) {
        return adRepository.findById(id);
    }

    // ── DASHBOARD STATS ──
    public long countPendingAds() {
        return adRepository.countByStatus(Advertisement.Status.PENDING);
    }

    public long countActiveAds() {
        return adRepository.countByStatus(Advertisement.Status.APPROVED);
    }

    public BigDecimal totalAdRevenue() {
        return adRepository.totalAdRevenue();
    }

    public long totalAdCount() {
        return adRepository.count();
    }
}