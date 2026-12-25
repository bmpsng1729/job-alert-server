package com.jobalert.server.adapter.out.repository.mapper;

import com.jobalert.server.adapter.out.repository.entity.JpaConsentEntity;
import com.jobalert.server.domain.model.Consent;
import org.springframework.stereotype.Component;

@Component
public class ConsentEntityMapper {

	public JpaConsentEntity toEntity(Consent consent) {
		return new JpaConsentEntity(consent.id(), consent.userId(), consent.purpose(), consent.noticeVersion(),
				consent.grantedAt(), consent.withdrawnAt());
	}

	public Consent toDomain(JpaConsentEntity entity) {
		return new Consent(entity.getId(), entity.getUserId(), entity.getPurpose(), entity.getNoticeVersion(),
				entity.getGrantedAt(), entity.getWithdrawnAt());
	}
}
