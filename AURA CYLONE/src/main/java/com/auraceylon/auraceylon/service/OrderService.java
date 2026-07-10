package com.auraceylon.auraceylon.service;

import com.auraceylon.auraceylon.dto.CartItem;
import com.auraceylon.auraceylon.entity.*;
import com.auraceylon.auraceylon.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class OrderService {

    @Autowired private OrderRepository orderRepository;
    @Autowired private BatchRepository batchRepository;
    @Autowired private NotificationService notificationService;
    @Autowired private BatchService batchService;
    @Autowired private RecallNoticeService recallNoticeService;

    // ── CREATE ORDER from cart ──
    @Transactional
    public Order createOrder(User customer,
                             Map<String, CartItem> cart,
                             String shippingName,
                             String shippingAddress,
                             String shippingCity,
                             String shippingPhone,
                             String transactionId,
                             String promoCodeUsed,
                             BigDecimal discountAmount) {

        Order order = new Order();
        order.setCustomer(customer);
        order.setShippingName(shippingName);
        order.setShippingAddress(shippingAddress);
        order.setShippingCity(shippingCity);
        order.setShippingPhone(shippingPhone);
        order.setTransactionId(transactionId);
        order.setStatus(Order.Status.CONFIRMED);
        order.setPromoCodeUsed(promoCodeUsed);
        order.setDiscountAmount(discountAmount);

        BigDecimal total = BigDecimal.ZERO;

        // Block purchase if any line references a batch with an active product issue notice
        // (matches /cart/add — also catches carts created before a notice was posted).
        for (CartItem cartItem : cart.values()) {
            Batch batch = batchRepository.findById(cartItem.getBatchId())
                    .orElseThrow(() -> new RuntimeException("Batch not found: " + cartItem.getBatchId()));
            if (recallNoticeService.activeForBatch(batch).isPresent()) {
                String spice = (batch.getSubmission() != null && batch.getSubmission().getSpiceName() != null)
                        ? batch.getSubmission().getSpiceName()
                        : "product";
                throw new IllegalStateException(
                        "Cannot complete purchase: \"" + spice + "\" (batch " + batch.getBatchCode()
                                + ") has an active product issue notice. Remove it from your cart.");
            }
        }

        for (CartItem cartItem : cart.values()) {
            Batch batch = batchRepository.findById(cartItem.getBatchId())
                    .orElseThrow(() -> new RuntimeException("Batch not found: " + cartItem.getBatchId()));

            OrderItem item = new OrderItem();
            item.setOrder(order);
            item.setBatch(batch);
            item.setQuantity(cartItem.getQuantity());
            item.setUnitPrice(cartItem.getUnitPrice());
            item.setSubtotal(cartItem.getSubtotal());

            // Map size string to enum
            item.setSize(switch (cartItem.getSize()) {
                case "100g" -> OrderItem.Size.SIZE_100G;
                case "250g" -> OrderItem.Size.SIZE_250G;
                default     -> OrderItem.Size.SIZE_500G;
            });

            // Deduct stock from batch
            switch (item.getSize()) {
                case SIZE_100G -> batch.setStock100g(Math.max(0, batch.getStock100g() - cartItem.getQuantity()));
                case SIZE_250G -> batch.setStock250g(Math.max(0, batch.getStock250g() - cartItem.getQuantity()));
                case SIZE_500G -> batch.setStock500g(Math.max(0, batch.getStock500g() - cartItem.getQuantity()));
            }
            batchRepository.save(batch);
            // Keep the Batch.Status enum in sync with remaining sachets so
            // admin dashboards and the public trace page show the right badge.
            batchService.refreshStatus(batch);

            order.getItems().add(item);
            total = total.add(cartItem.getSubtotal());
        }

        BigDecimal discount = (discountAmount == null ? BigDecimal.ZERO : discountAmount);
        if (discount.compareTo(BigDecimal.ZERO) < 0) discount = BigDecimal.ZERO;
        if (discount.compareTo(total) > 0) discount = total;
        order.setTotalAmount(total.subtract(discount));
        return orderRepository.save(order);
    }

    // ── CUSTOMER: their own orders ──
    public List<Order> getOrdersByCustomer(User customer) {
        return orderRepository.findByCustomerOrderByCreatedAtDesc(customer);
    }

    // ── ADMIN: all orders ──
    public List<Order> getAllOrders() {
        return orderRepository.findAllByOrderByCreatedAtDesc();
    }

    public Optional<Order> getById(Long id) {
        return orderRepository.findById(id);
    }

    // ── STATS for dashboard ──
    public long countPendingOrders() {
        return orderRepository.countByStatus(Order.Status.PENDING);
    }

    public BigDecimal totalRevenue() {
        return orderRepository.totalRevenue();
    }

    public long totalOrderCount() {
        return orderRepository.count();
    }

    /**
     * Admin-driven order lifecycle update. The spec explicitly calls out
     * admin order-status management + customer notification, so every
     * transition that actually changes the status produces a notification
     * in the customer's inbox.
     */
    public void updateStatus(Long orderId, Order.Status newStatus) {
        if (orderId == null || newStatus == null) return;
        orderRepository.findById(orderId).ifPresent(order -> {
            if (order.getStatus() == newStatus) return;
            order.setStatus(newStatus);
            orderRepository.save(order);

            // Use a friendly, customer-facing label for the email-style message
            String label = switch (newStatus) {
                case PENDING    -> "Pending";
                case CONFIRMED  -> "Confirmed";
                case PROCESSING -> "Processing";
                case SHIPPED    -> "Shipped";
                case DELIVERED  -> "Delivered";
                case CANCELLED  -> "Cancelled";
            };
            Notification.Type t = (newStatus == Order.Status.CANCELLED)
                    ? Notification.Type.WARNING
                    : (newStatus == Order.Status.DELIVERED ? Notification.Type.SUCCESS
                                                           : Notification.Type.INFO);
            notificationService.notify(order.getCustomer(), t,
                    "Order #" + order.getId() + " — " + label,
                    "Your order status has been updated to " + label + ".",
                    "/customer/orders");
        });
    }
}