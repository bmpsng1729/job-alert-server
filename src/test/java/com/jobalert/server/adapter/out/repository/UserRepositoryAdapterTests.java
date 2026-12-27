package com.jobalert.server.adapter.out.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.jobalert.server.domain.exception.UserAlreadyExistsException;
import com.jobalert.server.domain.model.User;
import com.jobalert.server.domain.model.UserStatus;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

/** Uses the same settings as JobAlertServerApplicationTests, so both share one running app. */
@SpringBootTest(properties = "app.client-origin=http://localhost:5173")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserRepositoryAdapterTests {

	private static final Instant CREATED = Instant.parse("2026-01-02T03:04:05Z");
	private static final Instant VERIFIED = Instant.parse("2026-02-03T04:05:06Z");

	@Autowired
	private UserRepositoryAdapter adapter;

	@Autowired
	private UserJpaRepository users;

	@BeforeEach
	void clearUsers() {
		users.deleteAll();
	}

	@Test
	void updatingFromGoogleKeepsEveryOtherField() {
		User user = adapter.save(new User(null, "google-1", "old@example.com", "Old Name", "https://example.com/old.jpg", "+910000000001", VERIFIED,
				UserStatus.ACTIVE, CREATED));

		user.updateFromGoogle("new@example.com", "New Name", "https://example.com/new.jpg");
		adapter.save(user);

		assertThat(adapter.findById(user.getId())).get().usingRecursiveComparison()
				.isEqualTo(new User(user.getId(), "google-1", "new@example.com", "New Name", "https://example.com/new.jpg", "+910000000001", VERIFIED,
						UserStatus.ACTIVE, CREATED));
	}

	@Test
	void aSecondUserForTheSameGoogleAccountIsRefused() {
		adapter.save(User.register("google-1", "a@example.com", "A", null));

		assertThatThrownBy(() -> adapter.save(User.register("google-1", "b@example.com", "B", null)))
				.isInstanceOf(UserAlreadyExistsException.class);
	}

	@Test
	void otherDatabaseErrorsAreNotReportedAsADuplicate() {
		assertThatThrownBy(() -> adapter.save(User.register("google-1", null, "A", null)))
				.isInstanceOf(DataIntegrityViolationException.class);
	}
}
