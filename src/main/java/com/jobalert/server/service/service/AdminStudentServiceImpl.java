package com.jobalert.server.service.service;

import com.jobalert.server.domain.exception.NotAnAdminException;
import com.jobalert.server.domain.model.Admin;
import com.jobalert.server.domain.model.AuditAction;
import com.jobalert.server.domain.model.StudentFilter;
import com.jobalert.server.domain.model.StudentPage;
import com.jobalert.server.service.port.in.AdminStudentUseCase;
import com.jobalert.server.service.port.out.AdminRepository;
import com.jobalert.server.service.port.out.AuditLogRepository;
import com.jobalert.server.service.port.out.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class AdminStudentServiceImpl implements AdminStudentUseCase {

	private static final int PAGE_SIZE = 20;

	private final StudentRepository studentRepository;
	private final AdminRepository adminRepository;
	private final AuditLogRepository auditLogRepository;

	AdminStudentServiceImpl(StudentRepository studentRepository, AdminRepository adminRepository,
			AuditLogRepository auditLogRepository) {
		this.studentRepository = studentRepository;
		this.adminRepository = adminRepository;
		this.auditLogRepository = auditLogRepository;
	}

	@Override
	@Transactional
	public StudentPage list(String adminEmail, StudentFilter filter, int page) {
		Admin admin = adminRepository.findByEmail(adminEmail).orElseThrow(NotAnAdminException::new);
		auditLogRepository.save(admin.id(), AuditAction.VIEW_STUDENTS, "users", null);
		return studentRepository.findPage(filter, page, PAGE_SIZE);
	}
}
