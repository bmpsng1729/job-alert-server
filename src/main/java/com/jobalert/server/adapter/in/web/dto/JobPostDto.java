package com.jobalert.server.adapter.in.web.dto;

import com.jobalert.server.domain.model.AgeRelaxation;
import com.jobalert.server.domain.model.AllowedGender;
import com.jobalert.server.domain.model.JobPost;
import com.jobalert.server.domain.model.PostQualification;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** One post with its eligibility rules, used in both the request and the response. The id is ignored in a request. */
public record JobPostDto(
		@Schema(accessMode = Schema.AccessMode.READ_ONLY)
		Long id,

		@NotBlank(message = "postName is required")
		@Size(max = 255, message = "postName must be at most 255 characters")
		String postName,

		@Min(value = 0, message = "vacancies must be 0 or more")
		Integer vacancies,

		@Min(value = 0, message = "minAge must be between 0 and 100")
		@Max(value = 100, message = "minAge must be between 0 and 100")
		Integer minAge,

		@Min(value = 0, message = "maxAge must be between 0 and 100")
		@Max(value = 100, message = "maxAge must be between 0 and 100")
		Integer maxAge,

		LocalDate ageAsOn,

		@NotNull(message = "genderAllowed is required")
		@Pattern(regexp = "ANY|MALE|FEMALE", message = "genderAllowed must be ANY, MALE or FEMALE")
		String genderAllowed,

		@Pattern(regexp = "[A-Z]{2}", message = "stateCode must be two capital letters, such as JH")
		String stateCode,

		@Min(value = 0, message = "salaryMin must be 0 or more")
		Integer salaryMin,

		@Min(value = 0, message = "salaryMax must be 0 or more")
		Integer salaryMax,

		@Size(max = 20, message = "payLevel must be at most 20 characters")
		String payLevel,

		@NotEmpty(message = "Add at least one qualification to each post")
		@Size(max = 20, message = "Add at most 20 qualifications to a post")
		List<@NotNull(message = "A qualification cannot be null") @Valid PostQualificationDto> qualifications,

		@Size(max = 5, message = "Add at most 5 age relaxations to a post")
		List<@NotNull(message = "An age relaxation cannot be null") @Valid AgeRelaxationDto> ageRelaxations) {

	public static JobPostDto of(JobPost post) {
		List<PostQualificationDto> qualifications = new ArrayList<>();
		for (PostQualification qualification : post.qualifications()) {
			qualifications.add(PostQualificationDto.of(qualification));
		}
		List<AgeRelaxationDto> ageRelaxations = new ArrayList<>();
		for (AgeRelaxation relaxation : post.ageRelaxations()) {
			ageRelaxations.add(AgeRelaxationDto.of(relaxation));
		}
		return new JobPostDto(post.id(), post.postName(), post.vacancies(), post.minAge(), post.maxAge(),
				post.ageAsOn(), post.genderAllowed().name(), post.stateCode(), post.salaryMin(), post.salaryMax(),
				post.payLevel(), qualifications, ageRelaxations);
	}

	public JobPost toDomain() {
		List<PostQualification> qualificationList = new ArrayList<>();
		for (PostQualificationDto qualification : qualifications) {
			qualificationList.add(qualification.toDomain());
		}
		List<AgeRelaxation> relaxationList = new ArrayList<>();
		if (ageRelaxations != null) {
			for (AgeRelaxationDto relaxation : ageRelaxations) {
				relaxationList.add(relaxation.toDomain());
			}
		}
		return new JobPost(null, postName.strip(), vacancies, minAge, maxAge, ageAsOn,
				AllowedGender.valueOf(genderAllowed), stateCode, salaryMin, salaryMax,
				QualificationDto.emptyToNull(payLevel), qualificationList, relaxationList);
	}
}
