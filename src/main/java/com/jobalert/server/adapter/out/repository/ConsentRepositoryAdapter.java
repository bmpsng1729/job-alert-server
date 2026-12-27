package com.jobalert.server.adapter.out.repository;

import com.jobalert.server.adapter.out.repository.entity.JpaConsentEntity;
import com.jobalert.server.adapter.out.repository.mapper.ConsentEntityMapper;
import com.jobalert.server.domain.model.Consent;
import com.jobalert.server.service.port.out.ConsentRepository;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
class ConsentRepositoryAdapter implements ConsentRepository {

	private final ConsentJpaRepository jpaRepository;
	private final ConsentEntityMapper mapper;

	ConsentRepositoryAdapter(ConsentJpaRepository jpaRepository, ConsentEntityMapper mapper) {
		this.jpaRepository = jpaRepository;
		this.mapper = mapper;
	}

	@Override
	public List<Consent> findActiveByUserId(Long userId) {
		List<Consent> consents = new ArrayList<>();
		for (JpaConsentEntity entity : jpaRepository.findByUserIdAndWithdrawnAtIsNullOrderById(userId)) {
			consents.add(mapper.toDomain(entity));
		}
		return consents;
	}

	@Override
	public List<Consent> findAllByUserId(Long userId) {
		List<Consent> consents = new ArrayList<>();
		for (JpaConsentEntity entity : jpaRepository.findByUserIdOrderById(userId)) {
			consents.add(mapper.toDomain(entity));
		}
		return consents;
	}

	@Override
	public Consent save(Consent consent) {
		JpaConsentEntity savedEntity = jpaRepository.save(mapper.toEntity(consent));
		return mapper.toDomain(savedEntity);
	}
}
