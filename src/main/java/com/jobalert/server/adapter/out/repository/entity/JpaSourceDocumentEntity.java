package com.jobalert.server.adapter.out.repository.entity;

import com.jobalert.server.domain.model.SourceDocumentStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** A row of the source_documents table. {@code extracted} is JSON text. */
@Entity
@Table(name = "source_documents")
public class JpaSourceDocumentEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, updatable = false)
	private String url;

	@Column(nullable = false, updatable = false)
	private String fileHash;

	@JdbcTypeCode(SqlTypes.JSON)
	private String extracted;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false)
	private SourceDocumentStatus status;

	@Column(nullable = false, updatable = false)
	private Instant fetchedAt;

	protected JpaSourceDocumentEntity() {
	}

	public JpaSourceDocumentEntity(Long id, String url, String fileHash, String extracted,
			SourceDocumentStatus status, Instant fetchedAt) {
		this.id = id;
		this.url = url;
		this.fileHash = fileHash;
		this.extracted = extracted;
		this.status = status;
		this.fetchedAt = fetchedAt;
	}

	public Long getId() {
		return id;
	}

	public String getUrl() {
		return url;
	}

	public String getFileHash() {
		return fileHash;
	}

	public String getExtracted() {
		return extracted;
	}

	public SourceDocumentStatus getStatus() {
		return status;
	}

	public Instant getFetchedAt() {
		return fetchedAt;
	}
}
