package com.auraceylon.auraceylon.service;

import com.auraceylon.auraceylon.entity.User;
import com.auraceylon.auraceylon.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;

@Service
public class PromoCodeService {

    private final UserRepository userRepository;
    private final SecureRandom random = new SecureRandom();

    public PromoCodeService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Generates a unique promo code: first 2 letters of the user's name + 2 random digits.
     * Example: "Di nuja" -> "DI42"
     */
    public String generateForCustomerName(String fullName) {
        String prefix = firstTwoLetters(fullName);
        for (int i = 0; i < 50; i++) {
            int n = random.nextInt(100); // 00-99
            String code = prefix + String.format("%02d", n);
            if (!userRepository.existsByPromoCode(code)) return code;
        }
        // Fallback if many collisions
        return prefix + (100 + random.nextInt(900));
    }

    private String firstTwoLetters(String name) {
        if (name == null) return "AC";
        String cleaned = name.replaceAll("[^A-Za-z]", "").toUpperCase();
        if (cleaned.length() >= 2) return cleaned.substring(0, 2);
        if (cleaned.length() == 1) return cleaned + "X";
        return "AC";
    }

    public boolean isValidForDiscount(String promoCode, User currentCustomer) {
        if (promoCode == null || promoCode.isBlank() || currentCustomer == null) return false;
        String code = promoCode.trim().toUpperCase();
        // can't use own code
        if (currentCustomer.getPromoCode() != null && currentCustomer.getPromoCode().equalsIgnoreCase(code)) return false;
        return userRepository.findByPromoCode(code)
                .filter(u -> u.getRole() == User.Role.CUSTOMER)
                .isPresent();
    }
}

