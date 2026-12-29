package com.astronity.pos.common.security;

import com.astronity.pos.user.entity.User;
import com.astronity.pos.user.exception.UserNotFoundException;
import com.astronity.pos.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/** The signed-in staff member, from the access token's userId claim. */
@Component
@RequiredArgsConstructor
public class CurrentUser {
    private final UserRepository userRepository;

    public Long id() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
            Object id = jwt.getClaim("userId");
            if (id instanceof Number n) {
                return n.longValue();
            }
        }
        throw new AuthenticationCredentialsNotFoundException("No signed-in user");
    }

    /** a reference for foreign keys, without loading the row */
    public User reference() {
        return userRepository.getReferenceById(id());
    }

    public User load() {
        Long id = id();
        return userRepository.findById(id).orElseThrow(() -> new UserNotFoundException(id));
    }
}
