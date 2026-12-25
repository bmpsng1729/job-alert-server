package com.jobalert.server.adapter.out.repository.entity;

import com.jobalert.server.domain.model.QualificationLevel;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/** A row of the post_qualifications table. Add it with {@link JpaJobPostEntity#addQualification}. */
@Entity
@Table(name = "post_qualifications")
public class JpaPostQualificationEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "post_id", nullable = false, updatable = false)
	private JpaJobPostEntity post;

	@Convert(converter = QualificationLevelConverter.class)
	@Column(nullable = false)
	private QualificationLevel level;

	private String discipline;

	@Column(precision = 5, scale = 2)
	private BigDecimal minPercentage;

	protected JpaPostQualificationEntity() {
	}

	public JpaPostQualificationEntity(Long id, QualificationLevel level, String discipline,
			BigDecimal minPercentage) {
		this.id = id;
		this.level = level;
		this.discipline = discipline;
		this.minPercentage = minPercentage;
	}

	public Long getId() {
		return id;
	}

	public JpaJobPostEntity getPost() {
		return post;
	}

	public QualificationLevel getLevel() {
		return level;
	}

	public String getDiscipline() {
		return discipline;
	}

	public BigDecimal getMinPercentage() {
		return minPercentage;
	}

	/** Called only by the post, which keeps both sides in sync. */
	void linkTo(JpaJobPostEntity post) {
		this.post = post;
	}
}
