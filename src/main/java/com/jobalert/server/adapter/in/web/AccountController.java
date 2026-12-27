package com.jobalert.server.adapter.in.web;

import com.jobalert.server.adapter.in.web.dto.AccountDataResponse;
import com.jobalert.server.adapter.in.web.security.SessionTokens;
import com.jobalert.server.domain.model.User;
import com.jobalert.server.service.port.in.AccountUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/me")
@Tag(name = "My data", description = "Read or delete everything stored about the signed-in student.")
public class AccountController {

	private final AccountUseCase accountUseCase;
	private final SessionTokens sessions;

	public AccountController(AccountUseCase accountUseCase, SessionTokens sessions) {
		this.accountUseCase = accountUseCase;
		this.sessions = sessions;
	}

	@GetMapping("/data")
	@Operation(summary = "Get everything stored about the student")
	public AccountDataResponse getData(@AuthenticationPrincipal User user) {
		return AccountDataResponse.of(accountUseCase.getData(user.getId()));
	}

	@DeleteMapping
	@Operation(summary = "Delete the account and all its data", description = "This cannot be undone.")
	public ResponseEntity<Void> delete(@AuthenticationPrincipal User user) {
		accountUseCase.delete(user.getId());
		return ResponseEntity.noContent()
				.header(HttpHeaders.SET_COOKIE, sessions.clearCookie().toString())
				.build();
	}
}
