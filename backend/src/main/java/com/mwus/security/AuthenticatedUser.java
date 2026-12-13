package com.mwus.security;

import com.mwus.entity.Role;

/** The logged-in user as seen by controllers (obtained with @AuthenticationPrincipal). Never contains the password hash. */
public record AuthenticatedUser(Long id, String email, Role role) { }
