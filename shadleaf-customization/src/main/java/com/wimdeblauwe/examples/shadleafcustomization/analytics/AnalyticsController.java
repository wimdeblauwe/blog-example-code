package com.wimdeblauwe.examples.shadleafcustomization.analytics;

import com.wimdeblauwe.examples.shadleafcustomization.ticket.Ticket;
import com.wimdeblauwe.examples.shadleafcustomization.ticket.TicketPriority;
import com.wimdeblauwe.examples.shadleafcustomization.ticket.TicketRepository;
import com.wimdeblauwe.examples.shadleafcustomization.ticket.TicketStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.function.Function;
import java.util.stream.IntStream;

/**
 * The analytics dashboard of HelpDesk. The numbers are computed from the tickets in memory, with a made-up flow of
 * tickets per day, so the charts have something to show.
 */
@Controller
class AnalyticsController {
    private static final List<Integer> PERIODS = List.of(7, 30, 90);

    private final TicketRepository repository;

    AnalyticsController(TicketRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/admin/analytics")
    String dashboard(@RequestParam(defaultValue = "30") int days, Model model) {
        int period = PERIODS.contains(days) ? days : 30;
        LocalDate to = LocalDate.now();
        LocalDate from = to.minusDays(period - 1L);
        List<Ticket> tickets = repository.findAll();
        List<DailyTicketFlow> flow = flow(from, period);

        model.addAttribute("periods", PERIODS);
        model.addAttribute("period", period);
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        model.addAttribute("breakdowns", new TicketBreakdowns(tickets.size(),
                countBy(tickets, Arrays.stream(TicketStatus.values()).map(TicketStatus::getLabel).toList(), t -> t.status().getLabel()),
                countBy(tickets, Arrays.stream(TicketPriority.values()).map(TicketPriority::getLabel).toList(), t -> t.priority().getLabel()),
                countBy(tickets, TicketRepository.CATEGORIES, Ticket::categoryName)));
        model.addAttribute("activeCount", tickets.stream()
                .filter(t -> t.status() == TicketStatus.OPEN || t.status() == TicketStatus.IN_PROGRESS).count());
        model.addAttribute("createdInPeriod", flow.stream().mapToLong(DailyTicketFlow::created).sum());
        model.addAttribute("resolvedInPeriod", flow.stream().mapToLong(DailyTicketFlow::resolved).sum());
        model.addAttribute("flow", flow);
        model.addAttribute("averageResolution", "1d 19h");
        model.addAttribute("resolutionByPriority", List.of(
                new PriorityRow("Low", 1, "3d 0h"),
                new PriorityRow("Medium", 2, "1d 12h"),
                new PriorityRow("High", 1, "2d 0h"),
                new PriorityRow("Critical", 1, "1d 0h")));
        model.addAttribute("staff", TicketRepository.STAFF.stream()
                .map(name -> staffRow(name, tickets))
                .toList());
        return "analytics/dashboard";
    }

    private static List<CountByGroup> countBy(List<Ticket> tickets, List<String> labels,
                                              Function<Ticket, String> label) {
        return labels.stream()
                .map(l -> new CountByGroup(l, tickets.stream().filter(t -> label.apply(t).equals(l)).count()))
                .toList();
    }

    /** A made-up, but stable, number of created and resolved tickets per day. */
    private static List<DailyTicketFlow> flow(LocalDate from, int period) {
        Random random = new Random(42);
        return IntStream.range(0, period)
                .mapToObj(i -> new DailyTicketFlow(from.plusDays(i),
                        random.nextInt(3) == 0 ? 1 + random.nextInt(2) : 0,
                        random.nextInt(4) == 0 ? 1 : 0))
                .toList();
    }

    private static StaffRow staffRow(String name, List<Ticket> tickets) {
        List<Ticket> assigned = tickets.stream().filter(t -> Objects.equals(t.assigneeName(), name)).toList();
        long open = assigned.stream().filter(t -> t.status() == TicketStatus.OPEN).count();
        long inProgress = assigned.stream().filter(t -> t.status() == TicketStatus.IN_PROGRESS).count();
        long resolved = assigned.stream().filter(t -> t.resolvedAt() != null).count();
        return new StaffRow(name, true, open, inProgress, open + inProgress, resolved, resolved == 0 ? "—" : "1d 20h");
    }

    record CountByGroup(String label, long count) {
    }

    record DailyTicketFlow(LocalDate date, long created, long resolved) {
    }

    record TicketBreakdowns(long total, List<CountByGroup> byStatus, List<CountByGroup> byPriority,
                            List<CountByGroup> byCategory) {
    }

    record PriorityRow(String priority, long resolved, String average) {
    }

    record StaffRow(String name, boolean active, long open, long inProgress, long workload, long resolved,
                    String average) {
    }
}
