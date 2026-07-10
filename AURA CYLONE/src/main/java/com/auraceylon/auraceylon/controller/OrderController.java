package com.auraceylon.auraceylon.controller;

import com.auraceylon.auraceylon.dto.CartItem;
import com.auraceylon.auraceylon.entity.*;
import com.auraceylon.auraceylon.repository.BatchRepository;
import com.auraceylon.auraceylon.repository.UserRepository;
import com.auraceylon.auraceylon.service.RecallNoticeService;
import com.auraceylon.auraceylon.service.OrderService;
import com.auraceylon.auraceylon.service.PaymentService;
import com.auraceylon.auraceylon.service.PromoCodeService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

@Controller
public class OrderController {

    @Autowired private OrderService orderService;
    @Autowired private PaymentService paymentService;
    @Autowired private BatchRepository batchRepository;
    @Autowired private RecallNoticeService recallNoticeService;
    @Autowired private PromoCodeService promoCodeService;
    @Autowired private UserRepository userRepository;

    private static final String SESSION_PROMO_CODE = "appliedPromoCode";

    // ── HELPER: get or create cart from session ──
    @SuppressWarnings("unchecked")
    private Map<String, CartItem> getCart(HttpSession session) {
        Map<String, CartItem> cart = (Map<String, CartItem>) session.getAttribute("cart");
        if (cart == null) {
            cart = new LinkedHashMap<>();
            session.setAttribute("cart", cart);
        }
        return cart;
    }

    // ── ADD TO CART ──
    @PostMapping("/cart/add")
    public String addToCart(@RequestParam Long batchId,
                            @RequestParam String size,
                            @RequestParam(defaultValue = "1") Integer quantity,
                            HttpSession session,
                            RedirectAttributes ra) {

        Batch batch = batchRepository.findById(batchId)
                .orElseThrow(() -> new RuntimeException("Batch not found"));

        // Block purchase if there is an active issue notice for this batch
        if (recallNoticeService.activeForBatch(batch).isPresent()) {
            ra.addFlashAttribute("error", "This batch has an active issue notice and cannot be purchased right now.");
            return "redirect:/shop/product/" + batch.getSubmission().getSpiceName();
        }

        BigDecimal price = switch (size) {
            case "100g" -> batch.getPrice100g();
            case "250g" -> batch.getPrice250g();
            default     -> batch.getPrice500g();
        };

        int stock = switch (size) {
            case "100g" -> batch.getStock100g() != null ? batch.getStock100g() : 0;
            case "250g" -> batch.getStock250g() != null ? batch.getStock250g() : 0;
            default     -> batch.getStock500g() != null ? batch.getStock500g() : 0;
        };

        if (stock < quantity) {
            ra.addFlashAttribute("error", "Not enough stock available.");
            return "redirect:/shop/product/" + batch.getSubmission().getSpiceName();
        }

        String farmerName = batch.getSubmission().getFarmer().getFullName();
        String spiceName  = batch.getSubmission().getSpiceName();

        Map<String, CartItem> cart = getCart(session);
        String key = batchId + "_" + size;

        if (cart.containsKey(key)) {
            CartItem existing = cart.get(key);
            existing.setQuantity(existing.getQuantity() + quantity);
        } else {
            cart.put(key, new CartItem(batchId, spiceName, batch.getBatchCode(),
                    size, quantity, price, farmerName));
        }

        ra.addFlashAttribute("success", "Added to cart!");
        return "redirect:/cart";
    }

    // ── VIEW CART ──
    @GetMapping("/cart")
    public String viewCart(HttpSession session, Model model) {
        Map<String, CartItem> cart = getCart(session);

        BigDecimal total = cart.values().stream()
                .map(CartItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        model.addAttribute("cart", cart);
        model.addAttribute("cartTotal", total);
        model.addAttribute("cartCount", cart.size());
        return "customer/cart";
    }

    // ── REMOVE FROM CART ──
    @PostMapping("/cart/remove")
    public String removeFromCart(@RequestParam String cartKey, HttpSession session) {
        getCart(session).remove(cartKey);
        return "redirect:/cart";
    }

    // ── CLEAR CART ──
    @PostMapping("/cart/clear")
    public String clearCart(HttpSession session) {
        session.removeAttribute("cart");
        return "redirect:/cart";
    }

    // ── CHECKOUT PAGE ──
    @GetMapping("/checkout")
    public String checkoutPage(HttpSession session, Model model,
                               @AuthenticationPrincipal User user) {
        Map<String, CartItem> cart = getCart(session);

        if (cart.isEmpty()) return "redirect:/shop";

        BigDecimal subtotal = cart.values().stream()
                .map(CartItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        model.addAttribute("cart", cart);
        String applied = (String) session.getAttribute(SESSION_PROMO_CODE);
        BigDecimal discount = BigDecimal.ZERO;
        if (applied != null && promoCodeService.isValidForDiscount(applied, user)) {
            discount = subtotal.multiply(new BigDecimal("0.10")).setScale(2, java.math.RoundingMode.HALF_UP);
        } else {
            session.removeAttribute(SESSION_PROMO_CODE);
            applied = null;
        }
        model.addAttribute("cartSubtotal", subtotal);
        model.addAttribute("promoCode", applied);
        model.addAttribute("discountAmount", discount);
        model.addAttribute("cartTotal", subtotal.subtract(discount));
        model.addAttribute("user", user);
        return "customer/checkout";
    }

    @PostMapping("/checkout/apply-promo")
    public String applyPromo(@RequestParam(required = false) String promoCode,
                             HttpSession session,
                             @AuthenticationPrincipal User user,
                             RedirectAttributes ra) {
        String code = promoCode == null ? null : promoCode.trim().toUpperCase();
        if (code == null || code.isBlank()) {
            session.removeAttribute(SESSION_PROMO_CODE);
            ra.addFlashAttribute("error", "Promo code cleared.");
            return "redirect:/checkout";
        }
        if (!promoCodeService.isValidForDiscount(code, user)) {
            session.removeAttribute(SESSION_PROMO_CODE);
            ra.addFlashAttribute("error", "Invalid promo code.");
            return "redirect:/checkout";
        }
        session.setAttribute(SESSION_PROMO_CODE, code);
        ra.addFlashAttribute("success", "Promo code applied (10% discount).");
        return "redirect:/checkout";
    }

    // ── PROCESS PAYMENT + CREATE ORDER ──
    @PostMapping("/checkout/pay")
    public String processCheckout(
            @RequestParam String shippingName,
            @RequestParam String shippingAddress,
            @RequestParam String shippingCity,
            @RequestParam String shippingPhone,
            @RequestParam String cardNumber,
            @RequestParam String expiryMonth,
            @RequestParam String expiryYear,
            @RequestParam String cvv,
            @RequestParam String cardholderName,
            HttpSession session,
            @AuthenticationPrincipal User user,
            RedirectAttributes ra) {

        Map<String, CartItem> cart = getCart(session);
        if (cart.isEmpty()) return "redirect:/shop";

        BigDecimal subtotal = cart.values().stream()
                .map(CartItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        String applied = (String) session.getAttribute(SESSION_PROMO_CODE);
        BigDecimal discount = BigDecimal.ZERO;
        if (applied != null && promoCodeService.isValidForDiscount(applied, user)) {
            discount = subtotal.multiply(new BigDecimal("0.10")).setScale(2, java.math.RoundingMode.HALF_UP);
        } else {
            applied = null;
            session.removeAttribute(SESSION_PROMO_CODE);
        }
        BigDecimal total = subtotal.subtract(discount);

        try {
            // Process fake payment — throws exception if invalid card
            String transactionId = paymentService.processPayment(
                    cardNumber, expiryMonth, expiryYear, cvv, cardholderName);

            // Create order in DB
            Order order = orderService.createOrder(user, cart,
                    shippingName, shippingAddress, shippingCity, shippingPhone,
                    transactionId, applied, discount);

            // Save payment record
            paymentService.savePayment(user, total, Payment.Type.ORDER,
                    transactionId, order.getId(), cardNumber, cardholderName);

            // Clear cart
            session.removeAttribute("cart");
            session.removeAttribute(SESSION_PROMO_CODE);

            ra.addFlashAttribute("orderId", order.getId());
            ra.addFlashAttribute("transactionId", transactionId);
            ra.addFlashAttribute("totalAmount", total);
            return "redirect:/checkout/success";

        } catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
            ra.addFlashAttribute("shippingName", shippingName);
            ra.addFlashAttribute("shippingAddress", shippingAddress);
            ra.addFlashAttribute("shippingCity", shippingCity);
            ra.addFlashAttribute("shippingPhone", shippingPhone);
            return "redirect:/checkout";
        }
    }

    // ── SUCCESS PAGE ──
    @GetMapping("/checkout/success")
    public String successPage(Model model) {
        // Flash attributes are automatically added to model
        return "customer/order-success";
    }

    // ── ORDER HISTORY ──
    @GetMapping("/customer/orders")
    public String orderHistory(@AuthenticationPrincipal User user, Model model) {
        model.addAttribute("orders", orderService.getOrdersByCustomer(user));
        return "customer/order-history";
    }

    // ── ADMIN: ALL ORDERS ──
    @GetMapping("/admin/orders")
    public String adminOrders(Model model) {
        model.addAttribute("orders", orderService.getAllOrders());
        model.addAttribute("pendingCount", orderService.countPendingOrders());
        model.addAttribute("totalRevenue", orderService.totalRevenue());
        return "admin/orders";
    }

    // ── ADMIN: UPDATE ORDER STATUS ──
    // Drives the customer notification pipeline in OrderService#updateStatus.
    @PostMapping("/admin/orders/{id}/status")
    public String updateOrderStatus(@PathVariable("id") Long id,
                                    @RequestParam("status") Order.Status status,
                                    RedirectAttributes ra) {
        orderService.updateStatus(id, status);
        ra.addFlashAttribute("success", "Order #" + id + " updated to " + status.name() + ".");
        return "redirect:/admin/orders";
    }
}