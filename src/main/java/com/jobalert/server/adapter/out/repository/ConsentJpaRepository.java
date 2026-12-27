package com.jobalert.server.adapter.out.repository;

import com.jobalert.server.adapter.out.repository.entity.JpaConsentEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConsentJpaRepository extends JpaRepository<JpaConsentEntity, Long> {

	List<JpaConsentEntity> findByUserIdAndWithdrawnAtIsNullOrderById(Long userId);

	List<JpaConsentEntity> findByUserIdOrderById(Long userId);
}
