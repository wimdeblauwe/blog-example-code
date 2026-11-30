package com.wimdeblauwe.examples.shadleafcustomization.ticket;

import org.jspecify.annotations.Nullable;

public record TicketFilter(@Nullable TicketStatus status,
                           @Nullable TicketPriority priority,
                           @Nullable String category,
                           @Nullable String assignee) {

    public boolean isActive() {
        return status != null || priority != null || hasText(category) || hasText(assignee);
    }

    boolean matches(Ticket ticket) {
        return (status == null || ticket.status() == status)
               && (priority == null || ticket.priority() == priority)
               && (!hasText(category) || ticket.categoryName().equals(category))
               && (!hasText(assignee) || assignee.equals(ticket.assigneeName()));
    }

    private static boolean hasText(@Nullable String value) {
        return value != null && !value.isBlank();
    }
}
