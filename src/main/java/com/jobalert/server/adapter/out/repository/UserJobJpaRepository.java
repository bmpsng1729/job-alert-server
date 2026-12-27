package com.jobalert.server.adapter.out.repository;

import com.jobalert.server.adapter.out.repository.entity.JpaUserJobEntity;
import com.jobalert.server.adapter.out.repository.entity.UserJobId;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserJobJpaRepository extends JpaRepository<JpaUserJobEntity, UserJobId> {

	/** Reads userId inside the primary key. */
	List<JpaUserJobEntity> findByIdUserId(Long userId);

	void deleteByIdUserId(Long userId);
}
