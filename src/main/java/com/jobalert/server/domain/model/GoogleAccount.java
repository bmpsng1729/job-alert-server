package com.jobalert.server.domain.model;

/** The details of a Google account whose token has been checked. */
public record GoogleAccount(String sub, String email, String name) {
}
