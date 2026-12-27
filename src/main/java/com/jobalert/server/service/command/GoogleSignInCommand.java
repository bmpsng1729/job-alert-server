package com.jobalert.server.service.command;

/** adultConfirmed is true if the person ticked that they are 18 or older. */
public record GoogleSignInCommand(String idToken, boolean adultConfirmed) {
}
