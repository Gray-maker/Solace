package com.mwus.service;

import static com.mwus.dto.AuthDtos.*;

import com.mwus.entity.*;
import com.mwus.exception.*;
import com.mwus.repository.UserRepository;
import com.mwus.security.TokenService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Registration, login and logout. */
@Service
public class AuthService {

    // Used to spend similar time when the email is unknown, so response timing does not reveal which emails exist.
    private static final String DUMMY_HASH = "$2a$10$mWGrKQxfj/ay8dP/Fdxpj.A7mDLTAvB120G0UviJqIdbUfOukJupq";

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final TokenService tokens;
    private final AliasGenerator aliases;

    public AuthService(UserRepository users, PasswordEncoder encoder, TokenService tokens, AliasGenerator aliases) {
        this.users = users;
        this.encoder = encoder;
        this.tokens = tokens;
        this.aliases = aliases;
    }

    @Transactional
    public UserResponse register(RegisterRequest req) {
        if (!req.password().equals(req.confirmPassword())) {
            throw new BadRequestException("Password and confirmation do not match.");
        }
        String email = req.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists.");
        }
        User u = new User();
        u.setFullName(req.fullName().trim());
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(req.password())); // BCrypt hash, never the plaintext
        u.setRole(Role.STUDENT);                           // public registration can only create students
        u.setAccountStatus(AccountStatus.ACTIVE);
        u.setAnonymousAlias(aliases.next());
        return UserResponse.from(users.save(u));
    }

    @Transactional
    public LoginResponse login(LoginRequest req) {
        User user = users.findByEmailIgnoreCase(req.email().trim()).orElse(null);
        boolean ok = encoder.matches(req.password(), user == null ? DUMMY_HASH : user.getPasswordHash());
        if (user == null || !ok) {
            // Same message for "no such email" and "wrong password".
            throw new UnauthorizedException("Invalid email or password.");
        }
        if (user.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new ForbiddenOperationException("This account has been suspended. Please contact an administrator.");
        }
        TokenService.IssuedToken t = tokens.issue(user.getId());
        return new LoginResponse(t.token(), t.expiresAt(), UserResponse.from(user));
    }

    public void logout(String token) {
        if (token != null) tokens.revoke(token);
    }
}
