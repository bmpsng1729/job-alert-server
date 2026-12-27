package com.jobalert.server.domain.model;

import java.util.List;

/** Everything stored about one student. The profile is null if there is none. */
public record AccountData(User user, Profile profile, List<Consent> consents, List<StudentJob> appliedJobs) {
}
