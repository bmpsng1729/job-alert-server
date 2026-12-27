package com.jobalert.server.domain.model;

/** The details of a Google account whose token has been checked. photoUrl is null if there is no photo. */
public record GoogleAccount(String sub, String email, String name, String photoUrl) {
}
