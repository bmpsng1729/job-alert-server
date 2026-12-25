package com.jobalert.server.adapter.out.repository;

import com.jobalert.server.adapter.out.repository.entity.JpaUserEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface UserJpaRepository extends JpaRepository<JpaUserEntity, Long> {

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<JpaUserEntity> findWithLockById(Long id);

	Optional<JpaUserEntity> findByGoogleSub(String googleSub);
}
