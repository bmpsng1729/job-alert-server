package com.jobalert.server.domain.model;

import java.util.List;

/** One page of students, for admins. Pages start at 0, and the totals count every page. */
public record StudentPage(List<Student> students, int page, int size, long totalStudents, int totalPages) {
}
