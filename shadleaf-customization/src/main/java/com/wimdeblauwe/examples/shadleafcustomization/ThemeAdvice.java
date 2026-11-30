package com.wimdeblauwe.examples.shadleafcustomization;

import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Puts the name of the theme stylesheet in the model of every page, so the layout can load
 * {@code /css/themes/<theme>.css}. Each Spring profile (fern, orchard, aurora, siva) sets
 * {@code helpdesk.theme}; without a profile, there is no theme and the application looks like plain Shadleaf.
 */
@ControllerAdvice
class ThemeAdvice {

    private final @Nullable String theme;

    ThemeAdvice(@Value("${helpdesk.theme:#{null}}") @Nullable String theme) {
        this.theme = theme;
    }

    @ModelAttribute("theme")
    @Nullable String theme() {
        return theme;
    }
}
