package com.jobalert.server.adapter.out.repository;

import com.jobalert.server.adapter.out.repository.entity.JpaAdminEntity;
import com.jobalert.server.domain.model.AdminRole;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** On every start, adds a row for each new email in ADMIN_EMAILS. Jobs and the audit log point to these rows. */
@Component
class AdminSetup implements ApplicationRunner {

	private final AdminJpaRepository admins;
	private final List<String> adminEmails;

	AdminSetup(AdminJpaRepository admins, @Value("${app.admin-emails}") List<String> adminEmails) {
		this.admins = admins;
		this.adminEmails = adminEmails;
	}

	@Override
	public void run(ApplicationArguments args) {
		for (String adminEmail : adminEmails) {
			String email = adminEmail.strip();
			if (!email.isEmpty() && admins.findByEmailIgnoreCase(email).isEmpty()) {
				admins.save(new JpaAdminEntity(null, email, AdminRole.OWNER));
			}
		}
	}
}
