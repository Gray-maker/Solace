package com.mwus.controller;

import static com.mwus.dto.AuthDtos.*;

import com.mwus.security.AuthenticatedUser;
import com.mwus.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** /api/profile: the logged-in user's own profile. There is no user id in the URL, so nobody can target someone else. */
@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final UserService users;

    public ProfileController(UserService users) { this.users = users; }

    @GetMapping
    public UserResponse get(@AuthenticationPrincipal AuthenticatedUser me) {
        return users.get(me.id());
    }

    @PutMapping
    public UserResponse update(@AuthenticationPrincipal AuthenticatedUser me, @Valid @RequestBody UpdateProfileRequest req) {
        return users.update(me.id(), req);
    }

    @PutMapping("/password")
    public ResponseEntity<Void> changePassword(@AuthenticationPrincipal AuthenticatedUser me,
                                               @Valid @RequestBody ChangePasswordRequest req) {
        users.changePassword(me.id(), req);
        return ResponseEntity.noContent().build();
    }
}
