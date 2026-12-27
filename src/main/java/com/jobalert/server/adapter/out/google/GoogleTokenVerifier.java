package com.jobalert.server.adapter.out.google;

import com.jobalert.server.domain.exception.GoogleUnavailableException;
import com.jobalert.server.domain.exception.InvalidGoogleTokenException;
import com.jobalert.server.domain.model.GoogleAccount;
import com.jobalert.server.service.port.out.GoogleTokenPort;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;

/** Checks that a Google ID token is genuine, unexpired and issued for this app. */
@Component
public class GoogleTokenVerifier implements GoogleTokenPort {

	private static final String GOOGLE_KEYS_URL = "https://www.googleapis.com/oauth2/v3/certs";
	/** The size of the photo_url column. */
	private static final int MAX_PHOTO_URL_LENGTH = 1000;
	private static final Set<String> GOOGLE_ISSUERS = Set.of("https://accounts.google.com", "accounts.google.com");

	private final NimbusJwtDecoder decoder;

	@Autowired
	public GoogleTokenVerifier(@Value("${app.google-client-id}") String clientId) {
		this(clientId, NimbusJwtDecoder.withJwkSetUri(GOOGLE_KEYS_URL).build());
	}

	/** Lets tests supply their own signing key. */
	public GoogleTokenVerifier(String clientId, NimbusJwtDecoder decoder) {
		if (clientId.isBlank()) {
			throw new IllegalStateException("GOOGLE_CLIENT_ID is empty. Set it in .env");
		}
		decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
				new JwtTimestampValidator(),
				new JwtClaimValidator<Object>("iss", iss -> iss != null && GOOGLE_ISSUERS.contains(iss.toString())),
				new JwtClaimValidator<List<String>>("aud", aud -> aud != null && aud.contains(clientId)),
				new JwtClaimValidator<Object>("email_verified", verified -> Boolean.TRUE.equals(verified))));
		this.decoder = decoder;
	}

	@Override
	public GoogleAccount verify(String idToken) {
		try {
			Jwt token = decoder.decode(idToken);
			return new GoogleAccount(token.getSubject(), token.getClaimAsString("email"),
					token.getClaimAsString("name"), findPhotoUrl(token));
		} catch (BadJwtException e) {
			throw new InvalidGoogleTokenException(e);
		} catch (JwtException e) {
			throw new GoogleUnavailableException(e);
		}
	}

	/** The photo is optional, so one that cannot be used must not stop the sign-in. */
	private static String findPhotoUrl(Jwt token) {
		String photoUrl = token.getClaimAsString("picture");
		if (photoUrl == null || !photoUrl.startsWith("https://") || photoUrl.length() > MAX_PHOTO_URL_LENGTH) {
			return null;
		}
		return photoUrl;
	}
}
