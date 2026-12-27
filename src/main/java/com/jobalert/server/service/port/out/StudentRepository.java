package com.jobalert.server.service.port.out;

import com.jobalert.server.domain.model.StudentFilter;
import com.jobalert.server.domain.model.StudentPage;

public interface StudentRepository {

	/** Returns one page of the students who have a profile and an active profile consent, newest first. */
	StudentPage findPage(StudentFilter filter, int page, int size);
}
