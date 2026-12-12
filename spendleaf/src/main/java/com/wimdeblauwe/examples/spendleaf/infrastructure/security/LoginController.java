package com.wimdeblauwe.examples.spendleaf.infrastructure.security;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/login")
class LoginController {
    @GetMapping
    public String login() {
        return "login";
    }
}
