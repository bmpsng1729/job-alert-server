package com.jobalert.server.adapter.out.repository;

import com.jobalert.server.adapter.out.repository.entity.JpaUserQualificationEntity;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QualificationJpaRepository extends JpaRepository<JpaUserQualificationEntity, Long> {

	List<JpaUserQualificationEntity> findByUserIdOrderById(Long userId);

	List<JpaUserQualificationEntity> findByUserIdInOrderById(Collection<Long> userIds);

	void deleteByUserId(Long userId);
}
