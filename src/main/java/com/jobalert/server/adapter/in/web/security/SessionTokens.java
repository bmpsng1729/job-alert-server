package com.jobalert.server.adapter.in.web.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import com.jobalert.server.service.port.out.UserRepository;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Component;

/** Creates our own login token and the cookie that carries it. */
@Component
public class SessionTokens {

	public static final String COOKIE_NAME = "session";
	private static final String VERSION_CLAIM = "version";

	private final JwtEncoder encoder;
	private final JwtDecoder decoder;
	private final Duration lifetime;
	private final boolean secureCookie;
	private final UserRepository users;

	public SessionTokens(@Value("${app.jwt.secret}") String secret,
			@Value("${app.jwt.expires-in}") Duration lifetime,
			@Value("${app.cookie-secure}") boolean secureCookie,
			UserRepository users) {
		byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
		if (bytes.length < 32) {
			throw new IllegalStateException("JWT_SECRET must be at least 32 characters. Set it in .env");
		}
		SecretKey key = new SecretKeySpec(bytes, "HmacSHA256");
		this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
		this.decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
		this.lifetime = lifetime;
		this.secureCookie = secureCookie;
		this.users = users;
	}

	public JwtDecoder decoder() {
		return decoder;
	}

	public ResponseCookie createCookie(Long userId) {
		Instant now = Instant.now();
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.subject(userId.toString())
				.claim(VERSION_CLAIM, users.findSessionVersion(userId).orElseThrow())
				.issuedAt(now)
				.expiresAt(now.plus(lifetime))
				.build();
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
		return cookie(token, lifetime);
	}

	/** False if the student has signed out since this login, or has deleted the account. */
	public boolean isCurrent(Jwt token) {
		Number version = token.getClaim(VERSION_CLAIM);
		Optional<Integer> currentVersion = users.findSessionVersion(Long.valueOf(token.getSubject()));
		return version != null && currentVersion.isPresent() && version.intValue() == currentVersion.get();
	}

	/** Ends every login of the user in this token. Does nothing if the token is not valid any more. */
	public void end(String tokenText) {
		Jwt token;
		try {
			token = decoder.decode(tokenText);
		} catch (JwtException e) {
			return;
		}
		if (isCurrent(token)) {
			users.endSessions(Long.valueOf(token.getSubject()));
		}
	}

	public ResponseCookie clearCookie() {
		return cookie("", Duration.ZERO);
	}

	private ResponseCookie cookie(String value, Duration maxAge) {
		return ResponseCookie.from(COOKIE_NAME, value)
				.httpOnly(true)
				.secure(secureCookie)
				.sameSite("Lax")
				.path("/")
				.maxAge(maxAge)
				.build();
	}
}
