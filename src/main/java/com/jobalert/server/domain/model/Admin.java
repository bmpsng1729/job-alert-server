package com.jobalert.server.domain.model;

/** A person who may use the admin panel. They sign in with the Google account that has this email. */
public record Admin(Long id, String email, AdminRole role) {
}
