package com.auraceylon.auraceylon.controller;

import com.auraceylon.auraceylon.service.ComplaintService;
import com.auraceylon.auraceylon.service.RecallNoticeService;
import com.auraceylon.auraceylon.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.Comparator;
import java.util.Map;

@Controller
@RequestMapping("/admin")
public class AdminController {

    @Autowired private UserService userService;
    @Autowired private ComplaintService complaintService;
    @Autowired private RecallNoticeService recallService;

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        var allUsers = userService.getAllUsers();
        model.addAttribute("totalUsers",     allUsers.size());
        model.addAttribute("totalFarmers",   userService.countByRole("FARMER"));
        model.addAttribute("totalCustomers", userService.countByRole("CUSTOMER"));
        model.addAttribute("inactiveUsers",  userService.countInactive());
        // 5 most recently registered users
        var recent = allUsers.stream()
                .sorted(Comparator.comparing(
                        u -> u.getCreatedAt(), Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(5)
                .toList();
        model.addAttribute("recentUsers", recent);

        // Quality-support quick counters
        model.addAttribute("totalComplaints",  complaintService.total());
        model.addAttribute("pendingComplaints", complaintService.countPending());
        model.addAttribute("activeRecalls",    recallService.countActive());

        return "admin/admin-dashboard";
    }

    @GetMapping("/users")
    public String userManagement(Model model) {
        var allUsers = userService.getAllUsers();
        model.addAttribute("users",          allUsers);
        model.addAttribute("totalUsers",     allUsers.size());
        model.addAttribute("totalFarmers",   userService.countByRole("FARMER"));
        model.addAttribute("totalCustomers", userService.countByRole("CUSTOMER"));
        model.addAttribute("inactiveUsers",  userService.countInactive());
        model.addAttribute("totalPages",     1);
        model.addAttribute("currentPage",    1);
        return "admin/user-management";
    }

    @PostMapping("/users/{id}/toggle")
    @ResponseBody
    public ResponseEntity<?> toggleUser(
            @PathVariable Long id,
            @RequestBody Map<String, Boolean> body) {
        boolean active = body.getOrDefault("active", true);
        userService.setUserActive(id, active);
        return ResponseEntity.ok(Map.of("success", true, "active", active));
    }

    @DeleteMapping("/users/{id}")
    @ResponseBody
    public ResponseEntity<?> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return ResponseEntity.ok(Map.of("success", true));
    }
}