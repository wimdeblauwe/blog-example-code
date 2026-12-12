package com.wimdeblauwe.examples.spendleaf.infrastructure.security;

import io.github.wimdeblauwe.htmx.spring.boot.security.HxRedirectToPageAccessDeniedHandler;
import io.github.wimdeblauwe.htmx.spring.boot.security.HxRedirectToPageAuthenticationEntryPoint;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;

@Configuration
public class SecurityConfiguration {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) {
        http.authorizeHttpRequests(auth -> auth
                        // Shadleaf's CSS and JavaScript, htmx and the assets of the Vite build are needed on the
                        // login page, before anybody is signed in
                        .requestMatchers("/shadleaf/**", "/webjars/**", "/assets/**").permitAll()
                        .requestMatchers("/approvals/**").hasRole("MANAGER")
                        .anyRequest().authenticated())
                .formLogin(login -> login.loginPage("/login").permitAll())
                // Also allows /login?logout, the page after signing out
                .logout(logout -> logout.permitAll())
                // After the session expired, an htmx request gets HX-Redirect to the page it was made from, instead of
                // the login page swapped into its target. Every other request is redirected to the login page as before.
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(new HxRedirectToPageAuthenticationEntryPoint(
                                new LoginUrlAuthenticationEntryPoint("/login")))
                        // Does the same for a POST whose CSRF token expired with the session
                        .accessDeniedHandler(new HxRedirectToPageAccessDeniedHandler()));
        return http.build();
    }

    @Bean
    UserDetailsService userDetailsService() {
        // Demo users. {noop} stores the password as plain text, which is only acceptable for a demo.
        return new InMemoryUserDetailsManager(
                User.withUsername("alice").password("{noop}alice").roles("EMPLOYEE").build(),
                User.withUsername("bob").password("{noop}bob").roles("EMPLOYEE").build(),
                User.withUsername("carol").password("{noop}carol").roles("EMPLOYEE", "MANAGER").build());
    }
}
