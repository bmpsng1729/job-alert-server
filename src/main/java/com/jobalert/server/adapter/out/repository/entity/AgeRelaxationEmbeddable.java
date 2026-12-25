package com.jobalert.server.adapter.out.repository.entity;

import com.jobalert.server.domain.model.AgeRelaxationGroup;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** A row of the post_age_relaxations table. */
@Embeddable
public record AgeRelaxationEmbeddable(
		@Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR) @Column(nullable = false) AgeRelaxationGroup appliesTo,
		@Column(nullable = false) int extraYears) {
}
