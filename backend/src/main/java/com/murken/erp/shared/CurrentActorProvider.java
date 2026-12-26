package com.murken.erp.shared;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class CurrentActorProvider {

    public static final String DEFAULT_ACTOR = "system";

    public String currentActor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return DEFAULT_ACTOR;
        }
        String name = authentication.getName();
        return (name == null || name.isBlank()) ? DEFAULT_ACTOR : name.trim();
    }
}
