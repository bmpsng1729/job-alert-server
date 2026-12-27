package com.jobalert.server.adapter.out.repository;

import com.jobalert.server.adapter.out.repository.entity.JpaAdminEntity;
import com.jobalert.server.domain.model.Admin;
import com.jobalert.server.service.port.out.AdminRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Only the emails in ADMIN_EMAILS are admins. A row in the admins table alone gives no access. */
@Component
class AdminRepositoryAdapter implements AdminRepository {

	private final AdminJpaRepository admins;
	private final List<String> adminEmails;

	AdminRepositoryAdapter(AdminJpaRepository admins, @Value("${app.admin-emails}") List<String> adminEmails) {
		this.admins = admins;
		this.adminEmails = adminEmails;
	}

	@Override
	public Optional<Admin> findByEmail(String email) {
		if (!isInSettings(email)) {
			return Optional.empty();
		}
		Optional<JpaAdminEntity> row = admins.findByEmailIgnoreCase(email);
		if (row.isEmpty()) {
			return Optional.empty();
		}
		return Optional.of(new Admin(row.get().getId(), row.get().getEmail(), row.get().getRole()));
	}

	private boolean isInSettings(String email) {
		for (String adminEmail : adminEmails) {
			if (adminEmail.strip().equalsIgnoreCase(email)) {
				return true;
			}
		}
		return false;
	}
}
