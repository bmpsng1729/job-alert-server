package com.jobalert.server.adapter.out.repository.mapper;

import com.jobalert.server.adapter.out.repository.entity.AgeRelaxationEmbeddable;
import com.jobalert.server.adapter.out.repository.entity.JobFeeEmbeddable;
import com.jobalert.server.adapter.out.repository.entity.JpaJobEntity;
import com.jobalert.server.adapter.out.repository.entity.JpaJobPostEntity;
import com.jobalert.server.adapter.out.repository.entity.JpaPostQualificationEntity;
import com.jobalert.server.domain.model.AgeRelaxation;
import com.jobalert.server.domain.model.Job;
import com.jobalert.server.domain.model.JobDetails;
import com.jobalert.server.domain.model.JobFee;
import com.jobalert.server.domain.model.JobPost;
import com.jobalert.server.domain.model.PostQualification;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/** A job is one jobs row with its posts, and each post has its own qualifications and age relaxations. */
@Component
public class JobEntityMapper {

	public Job toDomain(JpaJobEntity job) {
		List<JobPost> posts = new ArrayList<>();
		for (JpaJobPostEntity post : job.getPosts()) {
			posts.add(toDomain(post));
		}
		return new Job(job.getId(), job.getOrganisation(), job.getAdvtNo(), job.getTitle(), job.getApplyStart(),
				job.getApplyEnd(), job.getExamDate(), job.getStatus(), posts);
	}

	/** The job with its links, texts and fees, which the job lists do not need. */
	public JobDetails toDetails(JpaJobEntity job) {
		List<JobFee> fees = new ArrayList<>();
		for (JobFeeEmbeddable row : job.getFees()) {
			fees.add(new JobFee(row.category(), row.gender(), row.amount()));
		}
		return new JobDetails(toDomain(job), job.getOfficialUrl(), job.getNotificationPdfUrl(), job.getHowToApply(),
				job.getDocumentsRequired(), fees);
	}

	private JobPost toDomain(JpaJobPostEntity post) {
		List<PostQualification> qualifications = new ArrayList<>();
		for (JpaPostQualificationEntity row : post.getQualifications()) {
			qualifications.add(new PostQualification(row.getLevel(), row.getDiscipline(), row.getMinPercentage()));
		}

		List<AgeRelaxation> ageRelaxations = new ArrayList<>();
		for (AgeRelaxationEmbeddable row : post.getAgeRelaxations()) {
			ageRelaxations.add(new AgeRelaxation(row.appliesTo(), row.extraYears()));
		}

		return new JobPost(post.getId(), post.getPostName(), post.getVacancies(), post.getMinAge(), post.getMaxAge(),
				post.getAgeAsOn(), post.getGenderAllowed(), post.getStateCode(), post.getSalaryMin(),
				post.getSalaryMax(), post.getPayLevel(), qualifications, ageRelaxations);
	}
}
