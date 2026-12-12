package com.wimdeblauwe.examples.spendleaf.infrastructure.vo;

import org.springframework.util.Assert;

import java.security.Principal;

/**
 * The username of a user of the application, as Spring Security knows them.
 */
public record Username(String value) {
    public Username {
        Assert.hasText(value, "The Username value should not be empty");
    }

    public static Username of(Principal principal) {
        return new Username(principal.getName());
    }
}
