package com.auraceylon.auraceylon.controller;

import com.auraceylon.auraceylon.entity.User;
import com.auraceylon.auraceylon.repository.ProductComplaintRepository;
import com.auraceylon.auraceylon.service.RecallNoticeService;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/farmer")
public class FarmerIssueReportController {

    private final RecallNoticeService recallNoticeService;
    private final ProductComplaintRepository complaintRepository;

    public FarmerIssueReportController(RecallNoticeService recallNoticeService,
                                       ProductComplaintRepository complaintRepository) {
        this.recallNoticeService = recallNoticeService;
        this.complaintRepository = complaintRepository;
    }

    @GetMapping("/issue-report/{noticeId}")
    public String issueReport(@PathVariable Long noticeId,
                              @AuthenticationPrincipal User farmer,
                              Model model) {
        var opt = recallNoticeService.getForFarmerReport(noticeId, farmer);
        if (opt.isEmpty()) {
            return "redirect:/notifications";
        }

        var notice = opt.get();
        var batch = notice.getBatch();
        Long batchId = batch == null ? null : batch.getId();

        long complaintCount = (batchId == null) ? 0 : complaintRepository.countByBatch_Id(batchId);
        var latestComplaints = (batchId == null)
                ? java.util.List.of()
                : complaintRepository.findByBatch_IdOrderByCreatedAtDesc(batchId, PageRequest.of(0, 10));

        model.addAttribute("notice", notice);
        model.addAttribute("batch", batch);
        model.addAttribute("complaintCount", complaintCount);
        model.addAttribute("complaints", latestComplaints);
        return "farmer/issue-report";
    }
}

