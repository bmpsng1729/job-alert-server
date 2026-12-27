package com.jobalert.server.adapter.out.repository;

import com.jobalert.server.adapter.out.repository.entity.JpaAdminEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminJpaRepository extends JpaRepository<JpaAdminEntity, Long> {

	Optional<JpaAdminEntity> findByEmailIgnoreCase(String email);
}
