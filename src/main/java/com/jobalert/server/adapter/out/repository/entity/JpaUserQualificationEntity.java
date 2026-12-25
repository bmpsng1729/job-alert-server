package com.jobalert.server.adapter.out.repository.entity;

import com.jobalert.server.domain.model.QualificationLevel;
import com.jobalert.server.domain.model.QualificationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** A row of the user_qualifications table. */
@Entity
@Table(name = "user_qualifications")
public class JpaUserQualificationEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, updatable = false)
	private Long userId;

	@Convert(converter = QualificationLevelConverter.class)
	@Column(nullable = false)
	private QualificationLevel level;

	private String discipline;

	private String institution;

	private Integer passingYear;

	@Column(precision = 5, scale = 2)
	private BigDecimal percentage;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false)
	private QualificationStatus status;

	protected JpaUserQualificationEntity() {
	}

	public JpaUserQualificationEntity(Long id, Long userId, QualificationLevel level, String discipline,
			String institution, Integer passingYear, BigDecimal percentage, QualificationStatus status) {
		this.id = id;
		this.userId = userId;
		this.level = level;
		this.discipline = discipline;
		this.institution = institution;
		this.passingYear = passingYear;
		this.percentage = percentage;
		this.status = status;
	}

	public Long getId() {
		return id;
	}

	public Long getUserId() {
		return userId;
	}

	public QualificationLevel getLevel() {
		return level;
	}

	public String getDiscipline() {
		return discipline;
	}

	public String getInstitution() {
		return institution;
	}

	public Integer getPassingYear() {
		return passingYear;
	}

	public BigDecimal getPercentage() {
		return percentage;
	}

	public QualificationStatus getStatus() {
		return status;
	}
}
