package com.mwus.service;

import static com.mwus.dto.AuthDtos.*;

import com.mwus.entity.User;
import com.mwus.exception.*;
import com.mwus.repository.UserRepository;
import com.mwus.security.TokenService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Profile management for the logged-in user. */
@Service
public class UserService {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final TokenService tokens;

    public UserService(UserRepository users, PasswordEncoder encoder, TokenService tokens) {
        this.users = users;
        this.encoder = encoder;
        this.tokens = tokens;
    }

    public UserResponse get(Long userId) {
        return UserResponse.from(find(userId));
    }

    @Transactional
    public UserResponse update(Long userId, UpdateProfileRequest req) {
        User u = find(userId);
        String alias = req.anonymousAlias().trim();
        if (!alias.equals(u.getAnonymousAlias()) && users.existsByAnonymousAlias(alias)) {
            throw new ConflictException("That alias is already taken.");
        }
        u.setFullName(req.fullName().trim());
        u.setAnonymousAlias(alias);
        return UserResponse.from(users.save(u));
    }

    /** Changing the password signs the user out everywhere, so they log in again with the new one. */
    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest req) {
        User u = find(userId);
        if (!encoder.matches(req.currentPassword(), u.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect.");
        }
        if (!req.newPassword().equals(req.confirmPassword())) {
            throw new BadRequestException("New password and confirmation do not match.");
        }
        u.setPasswordHash(encoder.encode(req.newPassword()));
        users.save(u);
        tokens.revokeAllForUser(userId);
    }

    private User find(Long id) {
        return users.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found."));
    }
}
