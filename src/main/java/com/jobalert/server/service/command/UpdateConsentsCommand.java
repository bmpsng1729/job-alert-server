package com.jobalert.server.service.command;

/** The student's three choices: true gives consent, false withdraws it. */
public record UpdateConsentsCommand(Long userId, String noticeVersion, boolean profile, boolean emailAlerts,
		boolean whatsappAlerts) {
}
