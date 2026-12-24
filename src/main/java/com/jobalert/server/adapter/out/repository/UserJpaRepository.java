package com.jobalert.server.adapter.out.repository;

import com.jobalert.server.adapter.out.repository.entity.JpaUserEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserJpaRepository extends JpaRepository<JpaUserEntity, Long> {

	Optional<JpaUserEntity> findByGoogleSub(String googleSub);
}
