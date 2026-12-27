package com.jobalert.server.service.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.jobalert.server.domain.exception.UserAlreadyExistsException;
import com.jobalert.server.domain.model.GoogleAccount;
import com.jobalert.server.domain.model.User;
import com.jobalert.server.service.command.GoogleSignInCommand;
import com.jobalert.server.service.port.out.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class AuthServiceImplTests {

	@Test
	void twoFirstSignInsAtTheSameMomentShareOneUser() {
		UserRepository users = mock();
		User createdByTheOther = User.register("google-1", "a@example.com", "A", null);
		when(users.findByGoogleSub("google-1")).thenReturn(Optional.empty(), Optional.of(createdByTheOther));
		when(users.save(any())).thenThrow(new UserAlreadyExistsException(null));
		var service = new AuthServiceImpl(
				token -> new GoogleAccount("google-1", "a@example.com", "A", null), users, mock());

		assertThat(service.signInWithGoogle(new GoogleSignInCommand("token", true))).isSameAs(createdByTheOther);
	}
}
