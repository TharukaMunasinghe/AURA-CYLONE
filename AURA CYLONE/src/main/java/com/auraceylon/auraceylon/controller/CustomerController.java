package com.auraceylon.auraceylon.controller;

import com.auraceylon.auraceylon.entity.Order;
import com.auraceylon.auraceylon.entity.User;
import com.auraceylon.auraceylon.repository.UserRepository;
import com.auraceylon.auraceylon.service.AdvertisementService;
import com.auraceylon.auraceylon.service.MembershipService;
import com.auraceylon.auraceylon.service.OrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.math.BigDecimal;
import java.util.List;

@Controller
@RequestMapping("/customer")
public class CustomerController {

    @Autowired private UserRepository userRepository;
    @Autowired private OrderService orderService;
    @Autowired private MembershipService membershipService;
    @Autowired private AdvertisementService advertisementService;

    private User getCurrentUser(Authentication auth) {
        return userRepository.findByEmail(auth.getName()).orElseThrow();
    }

    // ── CUSTOMER DASHBOARD ──
    // Landing page after customer login. Shows at-a-glance stats,
    // recent orders, and shortcuts to key actions.
    @GetMapping("/dashboard")
    public String dashboard(Authentication auth, Model model) {
        User customer = getCurrentUser(auth);

        List<Order> orders = orderService.getOrdersByCustomer(customer);

        // Total spent = sum of totalAmount across non-cancelled orders
        BigDecimal totalSpent = orders.stream()
                .filter(o -> o.getStatus() != Order.Status.CANCELLED)
                .map(Order::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long pendingCount = orders.stream()
                .filter(o -> o.getStatus() == Order.Status.PENDING
                          || o.getStatus() == Order.Status.CONFIRMED
                          || o.getStatus() == Order.Status.PROCESSING
                          || o.getStatus() == Order.Status.SHIPPED)
                .count();

        long deliveredCount = orders.stream()
                .filter(o -> o.getStatus() == Order.Status.DELIVERED)
                .count();

        List<Order> recentOrders = orders.stream().limit(5).toList();

        model.addAttribute("customer",       customer);
        model.addAttribute("totalOrders",    orders.size());
        model.addAttribute("totalSpent",     totalSpent);
        model.addAttribute("pendingCount",   pendingCount);
        model.addAttribute("deliveredCount", deliveredCount);
        model.addAttribute("recentOrders",   recentOrders);
        model.addAttribute("isPremium",      membershipService.isPremium(customer));
        model.addAttribute("membership",
                membershipService.getMembership(customer).orElse(null));

        // Currently-approved ads from farmers — shown as featured spotlights
        model.addAttribute("activeAds", advertisementService.getActiveAds());

        return "customer/customer-dashboard";
    }
}
