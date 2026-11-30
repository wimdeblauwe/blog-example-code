package com.wimdeblauwe.examples.shadleafcustomization.home;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
class HomeController {

    @GetMapping({"/", "/home"})
    String home(Model model) {
        model.addAttribute("shortcuts", List.of(
                new Shortcut("Unassigned tickets", "Tickets that nobody works on yet.",
                        "/tickets?status=OPEN", "user-x"),
                new Shortcut("Critical and open", "Open tickets with critical priority.",
                        "/tickets?priority=CRITICAL", "triangle-alert"),
                new Shortcut("All tickets", "Browse and filter every ticket.", "/tickets", "ticket"),
                new Shortcut("New ticket", "Raise a ticket on a resident's behalf.", "/tickets/new", "circle-plus"),
                new Shortcut("Analytics", "Ticket trends, resolution times and staff workload.",
                        "/admin/analytics", "chart-column")));
        return "home";
    }

    /** A home page shortcut: a link to a common action, with a Lucide icon and a one-line description. */
    record Shortcut(String title, String description, String href, String icon) {
    }
}
