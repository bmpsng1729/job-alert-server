package com.jobalert.server.adapter.in.web;

import com.jobalert.server.adapter.in.web.dto.GoogleSignInRequest;
import com.jobalert.server.adapter.in.web.dto.SessionResponse;
import com.jobalert.server.adapter.in.web.security.SessionTokens;
import com.jobalert.server.domain.model.User;
import com.jobalert.server.service.command.GoogleSignInCommand;
import com.jobalert.server.service.port.in.AuthUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
@Tag(name = "Auth", description = "Login. The session is kept in an httpOnly cookie.")
public class AuthController {

	private final AuthUseCase auth;
	private final SessionTokens sessions;

	public AuthController(AuthUseCase auth, SessionTokens sessions) {
		this.auth = auth;
		this.sessions = sessions;
	}

	@PostMapping("/google")
	@Operation(summary = "Sign in with a Google ID token and set the session cookie")
	public ResponseEntity<SessionResponse> google(@Valid @RequestBody GoogleSignInRequest request) {
		User user = auth.signInWithGoogle(new GoogleSignInCommand(request.credential()));
		return ResponseEntity.ok()
				.header(HttpHeaders.SET_COOKIE, sessions.createCookie(user.getId()).toString())
				.body(SessionResponse.of(user, auth.findAdmin(user)));
	}

	@GetMapping("/me")
	@Operation(summary = "Get the signed-in user")
	public SessionResponse me(@AuthenticationPrincipal User user) {
		return SessionResponse.of(user, auth.findAdmin(user));
	}

	@PostMapping("/logout")
	@Operation(summary = "Clear the session cookie")
	public ResponseEntity<Void> logout() {
		return ResponseEntity.noContent()
				.header(HttpHeaders.SET_COOKIE, sessions.clearCookie().toString())
				.build();
	}
}
