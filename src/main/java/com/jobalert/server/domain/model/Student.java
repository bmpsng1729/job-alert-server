package com.jobalert.server.domain.model;

/** A user together with their saved profile. */
public record Student(User user, Profile profile) {
}
