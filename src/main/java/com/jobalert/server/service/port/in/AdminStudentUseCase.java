package com.jobalert.server.service.port.in;

import com.jobalert.server.domain.model.StudentFilter;
import com.jobalert.server.domain.model.StudentPage;

public interface AdminStudentUseCase {

	/**
	 * Returns one page of students, newest first, and records in the audit log that the admin saw them.
	 * Students who have not agreed to the use of their profile are left out.
	 */
	StudentPage list(String adminEmail, StudentFilter filter, int page);
}
