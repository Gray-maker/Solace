package com.mwus.security;

import com.mwus.entity.AccountStatus;
import com.mwus.entity.AuthSession;
import com.mwus.entity.User;
import com.mwus.repository.AuthSessionRepository;
import com.mwus.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Runs before every request. If the request has "Authorization: Bearer <token>" and the token matches a
 * non-expired session of an ACTIVE user, the request is marked as authenticated with that user's role.
 * Otherwise the request stays anonymous and Spring Security rejects it for protected URLs.
 */
public class TokenAuthFilter extends OncePerRequestFilter {

    private final AuthSessionRepository sessions;
    private final UserRepository users;

    public TokenAuthFilter(AuthSessionRepository sessions, UserRepository users) {
        this.sessions = sessions;
        this.users = users;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7).trim();
            Optional<AuthSession> session = sessions.findByTokenHash(TokenService.hash(token));
            if (session.isPresent() && session.get().getExpiresAt().isAfter(LocalDateTime.now())) {
                Optional<User> user = users.findById(session.get().getUserId());
                if (user.isPresent() && user.get().getAccountStatus() == AccountStatus.ACTIVE) {
                    User u = user.get();
                    AuthenticatedUser principal = new AuthenticatedUser(u.getId(), u.getEmail(), u.getRole());
                    var auth = new UsernamePasswordAuthenticationToken(principal, null,
                            List.of(new SimpleGrantedAuthority("ROLE_" + u.getRole().name())));
                    SecurityContextHolder.getContext().setAuthentication(auth);
                }
            }
        }
        chain.doFilter(request, response);
    }
}
