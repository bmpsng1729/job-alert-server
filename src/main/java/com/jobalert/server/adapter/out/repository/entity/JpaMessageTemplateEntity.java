package com.jobalert.server.adapter.out.repository.entity;

import com.jobalert.server.domain.model.Channel;
import com.jobalert.server.domain.model.TemplateApprovalStatus;
import com.jobalert.server.domain.model.TemplateCategory;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** A row of the message_templates table. */
@Entity
@Table(name = "message_templates")
public class JpaMessageTemplateEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false)
	private Channel channel;

	@Column(nullable = false)
	private String name;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false)
	private TemplateCategory category;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false)
	private TemplateApprovalStatus approvalStatus;

	@JdbcTypeCode(SqlTypes.LONGVARCHAR)
	@Column(nullable = false)
	private String body;

	protected JpaMessageTemplateEntity() {
	}

	public JpaMessageTemplateEntity(Long id, Channel channel, String name, TemplateCategory category,
			TemplateApprovalStatus approvalStatus, String body) {
		this.id = id;
		this.channel = channel;
		this.name = name;
		this.category = category;
		this.approvalStatus = approvalStatus;
		this.body = body;
	}

	public Long getId() {
		return id;
	}

	public Channel getChannel() {
		return channel;
	}

	public String getName() {
		return name;
	}

	public TemplateCategory getCategory() {
		return category;
	}

	public TemplateApprovalStatus getApprovalStatus() {
		return approvalStatus;
	}

	public String getBody() {
		return body;
	}
}
