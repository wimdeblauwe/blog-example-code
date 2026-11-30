package com.wimdeblauwe.examples.shadleafcustomization.ticket;

import org.jspecify.annotations.Nullable;

import java.time.LocalDateTime;

public record Ticket(long id,
                     String title,
                     String description,
                     String categoryName,
                     TicketPriority priority,
                     TicketStatus status,
                     String creatorName,
                     @Nullable String assigneeName,
                     LocalDateTime createdAt,
                     LocalDateTime lastUpdatedAt,
                     @Nullable LocalDateTime resolvedAt,
                     @Nullable LocalDateTime closedAt) {
}
