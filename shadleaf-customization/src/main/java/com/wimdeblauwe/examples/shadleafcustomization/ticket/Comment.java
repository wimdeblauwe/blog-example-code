package com.wimdeblauwe.examples.shadleafcustomization.ticket;

import java.time.LocalDateTime;

public record Comment(long ticketId, String authorName, boolean byRaiser, String content, LocalDateTime createdAt) {
}
