package com.auraceylon.auraceylon.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Routes that anyone (including anonymous visitors) can hit.
 * Role-scoped routes live in their own dedicated controllers.
 */
@Controller
public class PublicController {

    @GetMapping("/")
    public String home() {
        return "public/home";
    }
}
