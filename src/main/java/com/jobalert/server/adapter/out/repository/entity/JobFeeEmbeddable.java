package com.jobalert.server.adapter.out.repository.entity;

import com.jobalert.server.domain.model.FeeCategory;
import com.jobalert.server.domain.model.FeeGender;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** A row of the job_fees table. The amount is in rupees. */
@Embeddable
public record JobFeeEmbeddable(
		@Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR) @Column(nullable = false) FeeCategory category,
		@Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR) @Column(nullable = false) FeeGender gender,
		@Column(nullable = false) int amount) {
}
