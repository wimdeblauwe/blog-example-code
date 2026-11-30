package com.wimdeblauwe.examples.shadleafcustomization.ticket;

import io.github.wimdeblauwe.shadleaf.toast.Toast;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Locale;

@Controller
@RequestMapping("/tickets")
class TicketController {
    private final TicketRepository repository;

    TicketController(TicketRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    String list(@ModelAttribute("filter") TicketFilter filter,
                @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
                Model model) {
        Page<Ticket> tickets = repository.findAll(filter, pageable);
        model.addAttribute("pageTitle", "All Tickets");
        model.addAttribute("tickets", tickets);
        model.addAttribute("totalCount", repository.count());
        model.addAttribute("statuses", TicketStatus.values());
        model.addAttribute("priorities", TicketPriority.values());
        model.addAttribute("categories", TicketRepository.CATEGORIES);
        model.addAttribute("staff", TicketRepository.STAFF);
        return "tickets/list";
    }

    @GetMapping("/{id}")
    String details(@PathVariable long id, Model model) {
        model.addAttribute("commentForm", new CommentForm());
        return details(get(id), model);
    }

    @PostMapping("/{id}/status")
    String changeStatus(@PathVariable long id, @RequestParam TicketStatus to, RedirectAttributes redirectAttributes) {
        Ticket ticket = repository.changeStatus(get(id), to);
        return redirectWithToast(ticket, Toast.info("Ticket #" + id + " is now " + to.getLabel().toLowerCase(Locale.ROOT)),
                redirectAttributes);
    }

    @PostMapping("/{id}/assignee")
    String assign(@PathVariable long id, @RequestParam String assignee, RedirectAttributes redirectAttributes) {
        if (!TicketRepository.STAFF.contains(assignee)) {
            redirectAttributes.addFlashAttribute("toasts", List.of(Toast.warning("Choose a staff member first")));
            return "redirect:/tickets/" + id;
        }
        Ticket ticket = repository.assign(get(id), assignee);
        return redirectWithToast(ticket, Toast.success("Assigned to " + assignee), redirectAttributes);
    }

    @PostMapping("/{id}/comments")
    String addComment(@PathVariable long id, @Valid @ModelAttribute("commentForm") CommentForm form,
                      BindingResult bindingResult, Model model, RedirectAttributes redirectAttributes) {
        Ticket ticket = get(id);
        if (bindingResult.hasErrors()) {
            return details(ticket, model);
        }
        repository.addComment(ticket, form.getContent());
        return redirectWithToast(ticket, Toast.success("Comment posted"), redirectAttributes);
    }

    private String details(Ticket ticket, Model model) {
        model.addAttribute("ticket", ticket);
        model.addAttribute("comments", repository.findComments(ticket.id()));
        model.addAttribute("staff", TicketRepository.STAFF);
        return "tickets/details";
    }

    private Ticket get(long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private static String redirectWithToast(Ticket ticket, Toast toast, RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("toasts", List.of(toast));
        return "redirect:/tickets/" + ticket.id();
    }

    @GetMapping("/new")
    String create(Model model) {
        model.addAttribute("ticket", new CreateTicketForm());
        addFormOptions(model);
        return "tickets/create";
    }

    @PostMapping
    String create(@Valid @ModelAttribute("ticket") CreateTicketForm form, BindingResult bindingResult,
                  Model model, RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            addFormOptions(model);
            return "tickets/create";
        }
        Ticket ticket = repository.create(form);
        redirectAttributes.addFlashAttribute("toasts", List.of(
                Toast.success("Ticket #" + ticket.id() + " created")
                        .withDescription("It shows up as Open until someone is assigned.")));
        return "redirect:/tickets/" + ticket.id();
    }

    private static void addFormOptions(Model model) {
        model.addAttribute("categories", TicketRepository.CATEGORIES);
        model.addAttribute("priorities", TicketPriority.values());
    }
}
