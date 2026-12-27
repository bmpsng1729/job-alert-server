package com.jobalert.server.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jobalert.server.adapter.in.web.security.SessionTokens;
import com.jobalert.server.adapter.out.google.GoogleTokenVerifier;
import com.jobalert.server.adapter.out.repository.UserJpaRepository;
import com.jobalert.server.adapter.out.repository.entity.JpaUserEntity;
import com.jobalert.server.domain.model.User;
import com.jobalert.server.service.port.out.UserRepository;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import jakarta.servlet.http.Cookie;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;
import java.util.function.Consumer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Runs the real checks on tokens signed with a test key that stands in for Google's. */
@SpringBootTest(properties = "app.client-origin=http://localhost:5173")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthTests {

	private static final String CLIENT_ID = "test-client-id";
	private static final KeyPair GOOGLE_KEY = newKey();

	@TestConfiguration
	static class FakeGoogle {

		@Bean
		@Primary
		GoogleTokenVerifier testGoogleTokenVerifier() {
			return new GoogleTokenVerifier(CLIENT_ID,
					NimbusJwtDecoder.withPublicKey((RSAPublicKey) GOOGLE_KEY.getPublic()).build());
		}
	}

	@Autowired
	private MockMvc mvc;

	@Autowired
	private UserJpaRepository users;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private SessionTokens sessions;

	@BeforeEach
	void clearUsers() {
		users.deleteAll();
	}

	@Test
	void firstSignInCreatesAUserAndTheCookieKeepsThemSignedIn() throws Exception {
		Cookie session = signIn(googleToken(claims -> {}))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.user.email").value("student@example.com"))
				.andExpect(jsonPath("$.user.fullName").value("Sample Student"))
				.andExpect(jsonPath("$.user.photoUrl").value("https://example.com/photo.jpg"))
				.andExpect(jsonPath("$.user.status").value("ONBOARDING"))
				.andExpect(cookie().httpOnly("session", true))
				.andExpect(cookie().secure("session", true))
				.andExpect(cookie().sameSite("session", "Lax"))
				.andExpect(cookie().maxAge("session", 7 * 24 * 60 * 60))
				.andReturn().getResponse().getCookie("session");

		mvc.perform(get("/auth/me").cookie(session))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.user.email").value("student@example.com"));
	}

	@Test
	void signingInAgainUpdatesTheSameUser() throws Exception {
		signIn(googleToken(claims -> {})).andExpect(status().isOk());
		signIn(googleToken(claims -> claims.claim("email", "new@example.com").issuer("accounts.google.com")))
				.andExpect(status().isOk());

		assertThat(users.findAll()).singleElement().extracting(JpaUserEntity::getEmail).isEqualTo("new@example.com");
	}

	@Test
	void aPhotoThatCannotBeUsedIsLeftOut() throws Exception {
		String tooLong = "https://example.com/" + "a".repeat(1000);
		for (String picture : new String[] {null, "http://example.com/photo.jpg", tooLong}) {
			signIn(googleToken(claims -> claims.claim("picture", picture)))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.user.photoUrl").value(nullValue()));
		}
	}

	@Test
	void refusesTokensThatAreNotValidForThisApp() throws Exception {
		signIn("not-a-token").andExpect(status().isUnauthorized()).andExpect(jsonPath("$.error").exists());
		signIn(googleToken(claims -> claims.audience("another-app"))).andExpect(status().isUnauthorized());
		signIn(googleToken(claims -> claims.issuer("https://evil.example"))).andExpect(status().isUnauthorized());
		signIn(googleToken(claims -> claims.expirationTime(Date.from(Instant.now().minusSeconds(600)))))
				.andExpect(status().isUnauthorized());
		signIn(googleToken(claims -> claims.claim("email_verified", false))).andExpect(status().isUnauthorized());
		signIn(token(newKey(), claims -> {})).andExpect(status().isUnauthorized());

		assertThat(users.count()).isZero();
	}

	@Test
	void refusesAnEmptyCredential() throws Exception {
		signIn("").andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("credential is required"));
	}

	@Test
	void meNeedsAValidSession() throws Exception {
		mvc.perform(get("/auth/me").header("Origin", "http://localhost:5173"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.error").value("Please sign in."))
				.andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
		mvc.perform(get("/auth/me").cookie(new Cookie("session", "forged"))).andExpect(status().isUnauthorized());
		// A Google token is not one of our sessions.
		mvc.perform(get("/auth/me").cookie(new Cookie("session", googleToken(claims -> {}))))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void unlistedRoutesNeedALogin() throws Exception {
		mvc.perform(get("/admin/students")).andExpect(status().isUnauthorized());
	}

	@Test
	void blockedUsersLoseAccessAtOnce() throws Exception {
		User user = userRepository.save(User.register("google-123", "student@example.com", "Sample Student", null));
		Cookie session = new Cookie("session", sessions.createCookie(user.getId()).getValue());
		mvc.perform(get("/auth/me").cookie(session)).andExpect(status().isOk());

		user.block();
		userRepository.save(user);

		mvc.perform(get("/auth/me").cookie(session)).andExpect(status().isUnauthorized());
		signIn(googleToken(claims -> {})).andExpect(status().isForbidden()).andExpect(cookie().doesNotExist("session"));
	}

	@Test
	void logoutClearsTheCookie() throws Exception {
		mvc.perform(post("/auth/logout"))
				.andExpect(status().isNoContent())
				.andExpect(cookie().maxAge("session", 0));
	}

	@Test
	void signingOutEndsTheLoginItself() throws Exception {
		Cookie session = signIn(googleToken(claims -> {})).andReturn().getResponse().getCookie("session");

		mvc.perform(post("/auth/logout").cookie(session)).andExpect(status().isNoContent());

		// A copy of the old cookie does not work any more, and cannot end a newer login.
		mvc.perform(get("/auth/me").cookie(session)).andExpect(status().isUnauthorized());
		Cookie newSession = signIn(googleToken(claims -> {})).andReturn().getResponse().getCookie("session");
		mvc.perform(post("/auth/logout").cookie(session)).andExpect(status().isNoContent());
		mvc.perform(get("/auth/me").cookie(newSession)).andExpect(status().isOk());
	}

	@Test
	void savesNothingUntilANewStudentConfirmsTheirAge() throws Exception {
		String withoutAge = "{\"credential\":\"" + googleToken(claims -> {}) + "\"}";

		mvc.perform(post("/auth/google").contentType(MediaType.APPLICATION_JSON).content(withoutAge))
				.andExpect(status().isForbidden())
				.andExpect(cookie().doesNotExist("session"))
				.andExpect(jsonPath("$.error").value("Confirm that you are 18 or older before you sign in."));
		assertThat(users.count()).isZero();

		// Someone who has an account confirmed it before.
		signIn(googleToken(claims -> {})).andExpect(status().isOk());
		mvc.perform(post("/auth/google").contentType(MediaType.APPLICATION_JSON).content(withoutAge))
				.andExpect(status().isOk());
	}

	@Test
	void limitsSignInTriesFromOneAddress() throws Exception {
		// The test settings allow 50 in a minute. 101 tries go over that even if a new minute starts on the way.
		int refused = 0;
		for (int i = 0; i < 101; i++) {
			int status = mvc.perform(post("/auth/google").contentType(MediaType.APPLICATION_JSON)
							.content("{\"credential\":\"bad\"}")
							.with(request -> {
								request.setRemoteAddr("10.0.0.9");
								return request;
							}))
					.andReturn().getResponse().getStatus();
			if (status == 429) {
				refused = refused + 1;
			}
		}
		assertThat(refused).isPositive();
		signIn(googleToken(claims -> {})).andExpect(status().isOk());
	}

	@Test
	void aBadCookieDoesNotBlockSigningInAgain() throws Exception {
		mvc.perform(post("/auth/google").cookie(new Cookie("session", "old"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"credential\":\"" + googleToken(claims -> {}) + "\",\"adultConfirmed\":true}"))
				.andExpect(status().isOk());
	}

	@Test
	void onlyTheReactAppMaySignInFromABrowser() throws Exception {
		mvc.perform(options("/auth/google").header("Origin", "http://localhost:5173")
						.header("Access-Control-Request-Method", "POST")
						.header("Access-Control-Request-Headers", "content-type"))
				.andExpect(status().isOk())
				.andExpect(header().string("Access-Control-Allow-Credentials", "true"));
		mvc.perform(post("/auth/google").header("Origin", "https://evil.example")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"credential\":\"" + googleToken(claims -> {}) + "\"}"))
				.andExpect(status().isForbidden());
	}

	private ResultActions signIn(String credential) throws Exception {
		return mvc.perform(post("/auth/google")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"credential\":\"" + credential + "\",\"adultConfirmed\":true}"));
	}

	private static String googleToken(Consumer<JWTClaimsSet.Builder> changes) throws Exception {
		return token(GOOGLE_KEY, changes);
	}

	private static String token(KeyPair key, Consumer<JWTClaimsSet.Builder> changes) throws Exception {
		JWTClaimsSet.Builder claims = new JWTClaimsSet.Builder()
				.issuer("https://accounts.google.com")
				.audience(CLIENT_ID)
				.subject("google-123")
				.claim("email", "student@example.com")
				.claim("email_verified", true)
				.claim("name", "Sample Student")
				.claim("picture", "https://example.com/photo.jpg")
				.issueTime(new Date())
				.expirationTime(Date.from(Instant.now().plusSeconds(3600)));
		changes.accept(claims);
		SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), claims.build());
		jwt.sign(new RSASSASigner(key.getPrivate()));
		return jwt.serialize();
	}

	private static KeyPair newKey() {
		try {
			KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
			generator.initialize(2048);
			return generator.generateKeyPair();
		} catch (Exception e) {
			throw new IllegalStateException(e);
		}
	}
}
