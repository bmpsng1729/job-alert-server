package com.jobalert.server.adapter.in.web.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SignInLimiterTests {

	@Test
	void countsEachAddressAndStartsAgainInTheNextMinute() {
		SignInLimiter limiter = new SignInLimiter(2);

		assertThat(limiter.allow("1.1.1.1", 10)).isTrue();
		assertThat(limiter.allow("1.1.1.1", 10)).isTrue();
		assertThat(limiter.allow("1.1.1.1", 10)).isFalse();
		assertThat(limiter.allow("2.2.2.2", 10)).isTrue();
		assertThat(limiter.allow("1.1.1.1", 11)).isTrue();
	}
}
