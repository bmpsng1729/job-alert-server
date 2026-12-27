package com.jobalert.server.service.port.out;

import com.jobalert.server.domain.model.Admin;
import java.util.Optional;

public interface AdminRepository {

	/** Returns only emails listed in ADMIN_EMAILS. Capital and small letters count as the same. */
	Optional<Admin> findByEmail(String email);
}
