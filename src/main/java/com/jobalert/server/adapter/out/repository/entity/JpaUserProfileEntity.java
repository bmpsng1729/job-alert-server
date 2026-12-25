package com.jobalert.server.adapter.out.repository.entity;

import com.jobalert.server.domain.model.Category;
import com.jobalert.server.domain.model.Gender;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** A row of the user_profiles table. Its id is the id of the user, so it is set by us. */
@Entity
@Table(name = "user_profiles")
public class JpaUserProfileEntity {

	@Id
	private Long userId;

	@Column(nullable = false)
	private LocalDate dob;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false)
	private Gender gender;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false)
	private Category category;

	@Column(nullable = false)
	private String stateCode;

	@Column(nullable = false)
	private String district;

	@Column(name = "is_pwbd", nullable = false)
	private boolean pwbd;

	@Column(name = "is_ex_serviceman", nullable = false)
	private boolean exServiceman;

	@Column(nullable = false)
	private Instant updatedAt;

	protected JpaUserProfileEntity() {
	}

	public JpaUserProfileEntity(Long userId, LocalDate dob, Gender gender, Category category, String stateCode,
			String district, boolean pwbd, boolean exServiceman, Instant updatedAt) {
		this.userId = userId;
		this.dob = dob;
		this.gender = gender;
		this.category = category;
		this.stateCode = stateCode;
		this.district = district;
		this.pwbd = pwbd;
		this.exServiceman = exServiceman;
		this.updatedAt = updatedAt;
	}

	public Long getUserId() {
		return userId;
	}

	public LocalDate getDob() {
		return dob;
	}

	public Gender getGender() {
		return gender;
	}

	public Category getCategory() {
		return category;
	}

	public String getStateCode() {
		return stateCode;
	}

	public String getDistrict() {
		return district;
	}

	public boolean isPwbd() {
		return pwbd;
	}

	public boolean isExServiceman() {
		return exServiceman;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}
}
