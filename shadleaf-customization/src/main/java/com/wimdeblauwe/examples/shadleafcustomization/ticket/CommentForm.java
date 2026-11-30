package com.wimdeblauwe.examples.shadleafcustomization.ticket;

import jakarta.validation.constraints.NotBlank;
import org.jspecify.annotations.Nullable;

public class CommentForm {
    @NotBlank
    private @Nullable String content;

    public @Nullable String getContent() {
        return content;
    }

    public void setContent(@Nullable String content) {
        this.content = content;
    }
}
