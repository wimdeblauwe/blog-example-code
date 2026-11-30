package com.wimdeblauwe.examples.shadleafcustomization.ticket;

import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

import static com.wimdeblauwe.examples.shadleafcustomization.ticket.TicketPriority.*;
import static com.wimdeblauwe.examples.shadleafcustomization.ticket.TicketStatus.*;

/**
 * The tickets of HelpDesk's local seed data, kept in memory. This example is about the UI, so there is no database.
 */
@Component
public class TicketRepository {
    public static final List<String> CATEGORIES = List.of("Plumbing", "Electrical", "Carpentry", "Housekeeping",
            "Security", "Lift Maintenance", "Gardening");
    public static final List<String> STAFF = List.of("Ravi Kumar", "Anita Sharma", "Mohan Das", "Lakshmi Iyer");

    private final List<Ticket> tickets = new CopyOnWriteArrayList<>();
    private final List<Comment> comments = new CopyOnWriteArrayList<>();

    public TicketRepository() {
        LocalDateTime now = LocalDateTime.now().withSecond(0).withNano(0);
        tickets.add(ticket(1, "Kitchen sink leaking", "Water drips under the kitchen sink in flat A-101.",
                "Plumbing", HIGH, OPEN, "Priya Nair", "Ravi Kumar", now.minusDays(1), null, null));
        tickets.add(ticket(2, "Power outage in B block", "No power on the 3rd floor of B block since morning.",
                "Electrical", CRITICAL, IN_PROGRESS, "Arjun Reddy", "Anita Sharma", now.minusDays(2), null, null));
        tickets.add(ticket(3, "Bedroom door hinge broken", "The bedroom door in C-204 does not close properly.",
                "Carpentry", LOW, RESOLVED, "Meena Pillai", "Ravi Kumar", now.minusDays(6), now.minusDays(3), null));
        tickets.add(ticket(4, "Lobby not cleaned", "The A block lobby has not been cleaned for two days.",
                "Housekeeping", MEDIUM, CLOSED, "Priya Nair", "Mohan Das", now.minusDays(10), now.minusDays(9), now.minusDays(8)));
        tickets.add(ticket(5, "Main gate boom barrier stuck", "The boom barrier at the main gate stays open.",
                "Security", HIGH, OPEN, "Arjun Reddy", "Lakshmi Iyer", now.minusHours(5), null, null));
        tickets.add(ticket(6, "Lift stuck between floors", "The B block lift stopped between the 4th and 5th floor.",
                "Lift Maintenance", CRITICAL, RESOLVED, "Meena Pillai", "Anita Sharma", now.minusDays(14), now.minusDays(13), null));
        tickets.add(ticket(7, "Overgrown hedges near park", "Hedges along the children's park need trimming.",
                "Gardening", LOW, IN_PROGRESS, "Priya Nair", "Mohan Das", now.minusDays(4), null, null));
        tickets.add(ticket(8, "Bathroom tap not working", "The bathroom tap in D-302 gives no water.",
                "Plumbing", MEDIUM, CLOSED, "Arjun Reddy", "Ravi Kumar", now.minusDays(21), now.minusDays(19), now.minusDays(18)));
        tickets.add(ticket(9, "Corridor lights flickering", "Corridor lights on the 2nd floor of C block flicker.",
                "Electrical", MEDIUM, OPEN, "Meena Pillai", null, now.minusDays(3), null, null));
        tickets.add(ticket(10, "CCTV camera offline", "The camera covering the parking area shows no feed.",
                "Security", HIGH, RESOLVED, "Priya Nair", "Lakshmi Iyer", now.minusDays(27), now.minusDays(25), null));

        comments.add(new Comment(2, "Anita Sharma", false, "Checking the main distribution board for B block.", now.minusDays(1)));
        comments.add(new Comment(2, "Arjun Reddy", true, "Thanks, please update when power is back.", now.minusHours(20)));
        comments.add(new Comment(3, "Ravi Kumar", false, "Replaced the hinge. Please confirm the door closes.", now.minusDays(3)));
        comments.add(new Comment(6, "Anita Sharma", false, "Lift reset and serviced. Running normally now.", now.minusDays(13)));
        comments.add(new Comment(7, "Mohan Das", false, "Trimming scheduled for this weekend.", now.minusDays(2)));
    }

    public Page<Ticket> findAll(TicketFilter filter, Pageable pageable) {
        List<Ticket> matching = new ArrayList<>(tickets.stream().filter(filter::matches).toList());
        matching.sort(comparator(pageable.getSort()));
        int from = (int) Math.min(pageable.getOffset(), matching.size());
        int to = Math.min(from + pageable.getPageSize(), matching.size());
        return new PageImpl<>(matching.subList(from, to), pageable, matching.size());
    }

    public long count() {
        return tickets.size();
    }

    public Optional<Ticket> findById(long id) {
        return tickets.stream().filter(t -> t.id() == id).findFirst();
    }

    public List<Comment> findComments(long ticketId) {
        return comments.stream().filter(c -> c.ticketId() == ticketId).toList();
    }

    public List<Ticket> findAll() {
        return List.copyOf(tickets);
    }

    public Ticket create(CreateTicketForm form) {
        LocalDateTime now = LocalDateTime.now().withSecond(0).withNano(0);
        long id = tickets.stream().mapToLong(Ticket::id).max().orElse(0) + 1;
        Ticket ticket = ticket(id, form.getTitle(), form.getDescription(), form.getCategory(), form.getPriority(), OPEN,
                "Administrator", null, now, null, null);
        tickets.add(ticket);
        return ticket;
    }

    public Ticket changeStatus(Ticket ticket, TicketStatus status) {
        LocalDateTime now = LocalDateTime.now().withSecond(0).withNano(0);
        Ticket changed = new Ticket(ticket.id(), ticket.title(), ticket.description(), ticket.categoryName(),
                ticket.priority(), status, ticket.creatorName(), ticket.assigneeName(), ticket.createdAt(), now,
                status == RESOLVED ? now : ticket.resolvedAt(), status == CLOSED ? now : ticket.closedAt());
        return replace(changed);
    }

    public Ticket assign(Ticket ticket, String assignee) {
        Ticket changed = new Ticket(ticket.id(), ticket.title(), ticket.description(), ticket.categoryName(),
                ticket.priority(), ticket.status(), ticket.creatorName(), assignee, ticket.createdAt(),
                LocalDateTime.now().withSecond(0).withNano(0), ticket.resolvedAt(), ticket.closedAt());
        return replace(changed);
    }

    public void addComment(Ticket ticket, String content) {
        comments.add(new Comment(ticket.id(), "Administrator", false, content,
                LocalDateTime.now().withSecond(0).withNano(0)));
    }

    private Ticket replace(Ticket changed) {
        tickets.replaceAll(t -> t.id() == changed.id() ? changed : t);
        return changed;
    }

    private static Comparator<Ticket> comparator(Sort sort) {
        Comparator<Ticket> comparator = Comparator.comparing(Ticket::createdAt).reversed();
        Sort.Order order = sort.stream().findFirst().orElse(null);
        if (order != null) {
            Comparator<Ticket> byProperty = switch (order.getProperty()) {
                case "id" -> Comparator.comparingLong(Ticket::id);
                case "title" -> Comparator.comparing(Ticket::title, String.CASE_INSENSITIVE_ORDER);
                case "updatedAt" -> Comparator.comparing(Ticket::lastUpdatedAt);
                default -> Comparator.comparing(Ticket::createdAt);
            };
            comparator = order.isAscending() ? byProperty : byProperty.reversed();
        }
        return comparator;
    }

    private static Ticket ticket(long id, String title, String description, String category, TicketPriority priority,
                                 TicketStatus status, String creator, @Nullable String assignee,
                                 LocalDateTime createdAt, @Nullable LocalDateTime resolvedAt,
                                 @Nullable LocalDateTime closedAt) {
        LocalDateTime lastUpdatedAt = closedAt != null ? closedAt : resolvedAt != null ? resolvedAt : createdAt;
        return new Ticket(id, title, description, category, priority, status, creator, assignee, createdAt,
                lastUpdatedAt, resolvedAt, closedAt);
    }
}
