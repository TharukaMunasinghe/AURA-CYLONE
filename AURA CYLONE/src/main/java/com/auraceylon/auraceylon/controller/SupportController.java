package com.auraceylon.auraceylon.controller;

import com.auraceylon.auraceylon.service.AccountReactivationService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/support")
public class SupportController {

    private final AccountReactivationService reactivationService;

    public SupportController(AccountReactivationService reactivationService) {
        this.reactivationService = reactivationService;
    }

    @GetMapping("/reactivation")
    public String reactivationForm(@RequestParam(value = "email", required = false) String email,
                                   Model model) {
        model.addAttribute("email", email == null ? "" : email);
        return "public/reactivation-request";
    }

    @PostMapping("/reactivation")
    public String submitReactivation(@RequestParam("email") String email,
                                     @RequestParam("message") String message,
                                     RedirectAttributes ra) {
        try {
            reactivationService.submit(email, message);
            ra.addFlashAttribute("success",
                    "Request sent. Admin will review and reactivate your account if eligible.");
            return "redirect:/login";
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage() == null ? "Could not submit request." : ex.getMessage());
            ra.addFlashAttribute("email", email);
            ra.addFlashAttribute("message", message);
            return "redirect:/support/reactivation";
        }
    }
}

