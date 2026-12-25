package com.jobalert.server.domain.model;

import java.util.List;

/** Everything about one job. The PDF link and the two texts are null when they are not filled in. */
public record JobDetails(Job job, String officialUrl, String notificationPdfUrl, String howToApply,
		String documentsRequired, List<JobFee> fees) {
}
