package com.jobalert.server.service.command;

import com.jobalert.server.domain.model.JobDetails;

/** A new or edited job, and the admin who saves it. The job ID is null for a new job. The posts have no IDs. */
public record SaveJobCommand(String adminEmail, JobDetails job) {
}
