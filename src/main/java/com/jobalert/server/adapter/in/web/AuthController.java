package com.jobalert.server.adapter.in.web;

import com.jobalert.server.adapter.in.web.dto.GoogleSignInRequest;
import com.jobalert.server.adapter.in.web.dto.SessionResponse;
import com.jobalert.server.adapter.in.web.security.SessionTokens;
import com.jobalert.server.adapter.in.web.security.SignInLimiter;
import com.jobalert.server.domain.model.User;
import com.jobalert.server.service.command.GoogleSignInCommand;
import com.jobalert.server.service.port.in.AuthUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/auth")
@Tag(name = "Auth", description = "Login. The session is kept in an httpOnly cookie.")
public class AuthController {

	private final AuthUseCase auth;
	private final SessionTokens sessions;
	private final SignInLimiter signInLimiter;

	public AuthController(AuthUseCase auth, SessionTokens sessions, SignInLimiter signInLimiter) {
		this.auth = auth;
		this.sessions = sessions;
		this.signInLimiter = signInLimiter;
	}

	@PostMapping("/google")
	@Operation(summary = "Sign in with a Google ID token and set the session cookie",
			description = "A new account needs adultConfirmed: true, or 403 is returned and nothing is saved. "
					+ "Returns 429 after too many tries in one minute.")
	public ResponseEntity<SessionResponse> google(@Valid @RequestBody GoogleSignInRequest request,
			HttpServletRequest httpRequest) {
		if (!signInLimiter.allow(httpRequest.getRemoteAddr())) {
			throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
					"Too many sign-in tries. Wait a minute and try again.");
		}
		boolean adultConfirmed = Boolean.TRUE.equals(request.adultConfirmed());
		User user = auth.signInWithGoogle(new GoogleSignInCommand(request.credential(), adultConfirmed));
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
	@Operation(summary = "Sign out on all devices and clear the session cookie")
	public ResponseEntity<Void> logout(
			@CookieValue(name = SessionTokens.COOKIE_NAME, required = false) String token) {
		if (token != null && !token.isBlank()) {
			sessions.end(token);
		}
		return ResponseEntity.noContent()
				.header(HttpHeaders.SET_COOKIE, sessions.clearCookie().toString())
				.build();
	}
}
