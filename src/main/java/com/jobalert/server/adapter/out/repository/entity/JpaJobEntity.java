package com.jobalert.server.adapter.out.repository.entity;

import com.jobalert.server.domain.model.JobStatus;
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

/** A row of the jobs table, saved together with its posts and fees. */
@Entity
@Table(name = "jobs")
public class JpaJobEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private String organisation;

	@Column(nullable = false)
	private String advtNo;

	@Column(nullable = false)
	private String title;

	private LocalDate applyStart;

	private LocalDate applyEnd;

	private LocalDate examDate;

	@Column(nullable = false)
	private String officialUrl;

	private String notificationPdfUrl;

	@JdbcTypeCode(SqlTypes.LONGVARCHAR)
	private String howToApply;

	@JdbcTypeCode(SqlTypes.LONGVARCHAR)
	private String documentsRequired;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false)
	private JobStatus status;

	private Long sourceDocumentId;

	@Column(nullable = false, updatable = false)
	private Long createdBy;

	@OneToMany(mappedBy = "job", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
	@OrderBy("id")
	private List<JpaJobPostEntity> posts = new ArrayList<>();

	@ElementCollection(fetch = FetchType.LAZY)
	@CollectionTable(name = "job_fees", joinColumns = @JoinColumn(name = "job_id"))
	private Set<JobFeeEmbeddable> fees = new HashSet<>();

	protected JpaJobEntity() {
	}

	public JpaJobEntity(Long id, String organisation, String advtNo, String title, LocalDate applyStart,
			LocalDate applyEnd, LocalDate examDate, String officialUrl, String notificationPdfUrl, String howToApply,
			String documentsRequired, JobStatus status, Long sourceDocumentId, Long createdBy,
			List<JpaJobPostEntity> posts, Set<JobFeeEmbeddable> fees) {
		this.id = id;
		this.organisation = organisation;
		this.advtNo = advtNo;
		this.title = title;
		this.applyStart = applyStart;
		this.applyEnd = applyEnd;
		this.examDate = examDate;
		this.officialUrl = officialUrl;
		this.notificationPdfUrl = notificationPdfUrl;
		this.howToApply = howToApply;
		this.documentsRequired = documentsRequired;
		this.status = status;
		this.sourceDocumentId = sourceDocumentId;
		this.createdBy = createdBy;
		posts.forEach(this::addPost);
		this.fees.addAll(fees);
	}

	public Long getId() {
		return id;
	}

	public String getOrganisation() {
		return organisation;
	}

	public String getAdvtNo() {
		return advtNo;
	}

	public String getTitle() {
		return title;
	}

	public LocalDate getApplyStart() {
		return applyStart;
	}

	public LocalDate getApplyEnd() {
		return applyEnd;
	}

	public LocalDate getExamDate() {
		return examDate;
	}

	public String getOfficialUrl() {
		return officialUrl;
	}

	public String getNotificationPdfUrl() {
		return notificationPdfUrl;
	}

	public String getHowToApply() {
		return howToApply;
	}

	public String getDocumentsRequired() {
		return documentsRequired;
	}

	public JobStatus getStatus() {
		return status;
	}

	public Long getSourceDocumentId() {
		return sourceDocumentId;
	}

	public Long getCreatedBy() {
		return createdBy;
	}

	public List<JpaJobPostEntity> getPosts() {
		return Collections.unmodifiableList(posts);
	}

	public Set<JobFeeEmbeddable> getFees() {
		return Collections.unmodifiableSet(fees);
	}

	/** Takes over the details, posts and fees of the other job. Keeps the ID, the source and who created it. */
	public void replaceWith(JpaJobEntity other) {
		this.organisation = other.organisation;
		this.advtNo = other.advtNo;
		this.title = other.title;
		this.applyStart = other.applyStart;
		this.applyEnd = other.applyEnd;
		this.examDate = other.examDate;
		this.officialUrl = other.officialUrl;
		this.notificationPdfUrl = other.notificationPdfUrl;
		this.howToApply = other.howToApply;
		this.documentsRequired = other.documentsRequired;
		this.status = other.status;

		// Removing the old posts from the list also deletes their rows.
		this.posts.clear();
		for (JpaJobPostEntity post : other.posts) {
			addPost(post);
		}
		this.fees.clear();
		this.fees.addAll(other.fees);
	}

	/** Adds the post and links it back to this job. */
	public void addPost(JpaJobPostEntity post) {
		posts.add(post);
		post.linkTo(this);
	}

	/** Removes the post, which also deletes its row. */
	public void removePost(JpaJobPostEntity post) {
		if (posts.remove(post)) {
			post.linkTo(null);
		}
	}
}
