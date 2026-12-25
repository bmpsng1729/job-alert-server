package com.jobalert.server.domain.model;

/** The qualification a post asks for, and the student's own qualification that meets it. */
public record QualificationMatch(PostQualification needed, Qualification owned) {
}
