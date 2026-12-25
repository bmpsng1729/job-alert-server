package com.jobalert.server.adapter.out.repository.entity;

import com.jobalert.server.domain.model.AllowedGender;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** A row of the job_posts table, saved together with its job. Add it with {@link JpaJobEntity#addPost}. */
@Entity
@Table(name = "job_posts")
public class JpaJobPostEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "job_id", nullable = false, updatable = false)
	private JpaJobEntity job;

	@Column(nullable = false)
	private String postName;

	private Integer vacancies;

	private Integer minAge;

	private Integer maxAge;

	private LocalDate ageAsOn;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false)
	private AllowedGender genderAllowed;

	private String stateCode;

	private Integer salaryMin;

	private Integer salaryMax;

	private String payLevel;

	@OneToMany(mappedBy = "post", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
	@OrderBy("id")
	private List<JpaPostQualificationEntity> qualifications = new ArrayList<>();

	@ElementCollection(fetch = FetchType.LAZY)
	@CollectionTable(name = "post_age_relaxations", joinColumns = @JoinColumn(name = "post_id"))
	private Set<AgeRelaxationEmbeddable> ageRelaxations = new HashSet<>();

	protected JpaJobPostEntity() {
	}

	public JpaJobPostEntity(Long id, String postName, Integer vacancies, Integer minAge, Integer maxAge,
			LocalDate ageAsOn, AllowedGender genderAllowed, String stateCode, Integer salaryMin, Integer salaryMax,
			String payLevel, List<JpaPostQualificationEntity> qualifications,
			Set<AgeRelaxationEmbeddable> ageRelaxations) {
		this.id = id;
		this.postName = postName;
		this.vacancies = vacancies;
		this.minAge = minAge;
		this.maxAge = maxAge;
		this.ageAsOn = ageAsOn;
		this.genderAllowed = genderAllowed;
		this.stateCode = stateCode;
		this.salaryMin = salaryMin;
		this.salaryMax = salaryMax;
		this.payLevel = payLevel;
		qualifications.forEach(this::addQualification);
		this.ageRelaxations.addAll(ageRelaxations);
	}

	public Long getId() {
		return id;
	}

	public JpaJobEntity getJob() {
		return job;
	}

	public String getPostName() {
		return postName;
	}

	public Integer getVacancies() {
		return vacancies;
	}

	public Integer getMinAge() {
		return minAge;
	}

	public Integer getMaxAge() {
		return maxAge;
	}

	public LocalDate getAgeAsOn() {
		return ageAsOn;
	}

	public AllowedGender getGenderAllowed() {
		return genderAllowed;
	}

	public String getStateCode() {
		return stateCode;
	}

	public Integer getSalaryMin() {
		return salaryMin;
	}

	public Integer getSalaryMax() {
		return salaryMax;
	}

	public String getPayLevel() {
		return payLevel;
	}

	public List<JpaPostQualificationEntity> getQualifications() {
		return Collections.unmodifiableList(qualifications);
	}

	public Set<AgeRelaxationEmbeddable> getAgeRelaxations() {
		return Collections.unmodifiableSet(ageRelaxations);
	}

	/** Adds the qualification and links it back to this post. */
	public void addQualification(JpaPostQualificationEntity qualification) {
		qualifications.add(qualification);
		qualification.linkTo(this);
	}

	/** Removes the qualification, which also deletes its row. */
	public void removeQualification(JpaPostQualificationEntity qualification) {
		if (qualifications.remove(qualification)) {
			qualification.linkTo(null);
		}
	}

	/** Called only by the job, which keeps both sides in sync. */
	void linkTo(JpaJobEntity job) {
		this.job = job;
	}
}
