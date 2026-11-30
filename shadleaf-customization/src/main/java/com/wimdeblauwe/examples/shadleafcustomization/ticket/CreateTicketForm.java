package com.wimdeblauwe.examples.shadleafcustomization.ticket;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

public class CreateTicketForm {
    @NotBlank
    @Size(max = 200)
    private @Nullable String title;
    @NotBlank
    private @Nullable String category;
    @NotNull
    private TicketPriority priority = TicketPriority.MEDIUM;
    @NotBlank
    private @Nullable String description;

    public @Nullable String getTitle() {
        return title;
    }

    public void setTitle(@Nullable String title) {
        this.title = title;
    }

    public @Nullable String getCategory() {
        return category;
    }

    public void setCategory(@Nullable String category) {
        this.category = category;
    }

    public TicketPriority getPriority() {
        return priority;
    }

    public void setPriority(TicketPriority priority) {
        this.priority = priority;
    }

    public @Nullable String getDescription() {
        return description;
    }

    public void setDescription(@Nullable String description) {
        this.description = description;
    }
}
