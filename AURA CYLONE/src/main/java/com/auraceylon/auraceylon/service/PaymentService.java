package com.auraceylon.auraceylon.service;

import com.auraceylon.auraceylon.entity.Payment;
import com.auraceylon.auraceylon.entity.User;
import com.auraceylon.auraceylon.repository.PaymentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class PaymentService {

    @Autowired private PaymentRepository paymentRepository;

    // ── FAKE CARD VALIDATION ──
    // Returns transaction ID if valid, throws exception if invalid
    public String processPayment(String cardNumber, String expiryMonth,
                                 String expiryYear, String cvv,
                                 String cardholderName) {

        // Strip spaces from card number
        String cleanCard = cardNumber.replaceAll("\\s+", "");

        // Validate card number — must be 16 digits
        if (cleanCard.length() != 16 || !cleanCard.matches("\\d{16}")) {
            throw new RuntimeException("Invalid card number. Must be 16 digits.");
        }

        // Block obviously fake test cards
        if (cleanCard.equals("0000000000000000") || cleanCard.equals("1111111111111111")) {
            throw new RuntimeException("Payment declined.");
        }

        // Validate CVV — must be 3 digits
        if (cvv == null || !cvv.matches("\\d{3}")) {
            throw new RuntimeException("Invalid CVV. Must be 3 digits.");
        }

        // Validate cardholder name
        if (cardholderName == null || cardholderName.trim().length() < 2) {
            throw new RuntimeException("Invalid cardholder name.");
        }

        // Generate transaction ID
        return "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    // ── SAVE PAYMENT RECORD ──
    public Payment savePayment(User user, BigDecimal amount, Payment.Type type,
                               String transactionId, Long orderId,
                               String cardNumber, String cardholderName) {
        Payment payment = new Payment();
        payment.setUser(user);
        payment.setAmount(amount);
        payment.setType(type);
        payment.setStatus(Payment.Status.SUCCESS);
        payment.setTransactionId(transactionId);
        payment.setOrderId(orderId);
        payment.setCardholderName(cardholderName);

        // Store only last 4 digits
        String clean = cardNumber.replaceAll("\\s+", "");
        payment.setCardLastFour(clean.substring(clean.length() - 4));

        return paymentRepository.save(payment);
    }

    public BigDecimal totalOrderPayments() {
        return paymentRepository.totalOrderPayments();
    }
}