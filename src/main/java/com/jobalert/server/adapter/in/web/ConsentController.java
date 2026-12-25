package com.jobalert.server.adapter.in.web;

import com.jobalert.server.adapter.in.web.dto.ConsentsResponse;
import com.jobalert.server.adapter.in.web.dto.UpdateConsentsRequest;
import com.jobalert.server.domain.model.Consent;
import com.jobalert.server.domain.model.User;
import com.jobalert.server.service.command.UpdateConsentsCommand;
import com.jobalert.server.service.port.in.ConsentUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/me/consents")
@Tag(name = "Consents", description = "What the signed-in student has agreed to.")
public class ConsentController {

	private final ConsentUseCase consentUseCase;

	public ConsentController(ConsentUseCase consentUseCase) {
		this.consentUseCase = consentUseCase;
	}

	@GetMapping
	@Operation(summary = "Get the current consent choices")
	public ConsentsResponse getConsents(@AuthenticationPrincipal User user) {
		List<Consent> activeConsents = consentUseCase.getActive(user.getId());
		return ConsentsResponse.of(activeConsents);
	}

	@PutMapping
	@Operation(summary = "Give or withdraw consent",
			description = "Send all three choices and the version of the privacy notice that the student was shown.")
	public ConsentsResponse updateConsents(@AuthenticationPrincipal User user,
			@Valid @RequestBody UpdateConsentsRequest request) {
		UpdateConsentsCommand command = new UpdateConsentsCommand(user.getId(), request.noticeVersion(),
				request.profile(), request.emailAlerts(), request.whatsappAlerts());
		List<Consent> activeConsents = consentUseCase.update(command);
		return ConsentsResponse.of(activeConsents);
	}
}
