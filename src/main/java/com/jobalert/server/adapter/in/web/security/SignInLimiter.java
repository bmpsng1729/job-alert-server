package com.jobalert.server.adapter.in.web.security;

import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Limits sign-in tries from one internet address in each minute. The counts are kept in memory, so they
 * start again after a restart, and this works only while one copy of the server is running.
 */
@Component
public class SignInLimiter {

	private final int triesPerMinute;
	private final Map<String, Integer> tries = new HashMap<>();
	private long currentMinute = 0;

	public SignInLimiter(@Value("${app.sign-in-tries-per-minute}") int triesPerMinute) {
		this.triesPerMinute = triesPerMinute;
	}

	/** Counts this try. Returns false if there were too many in this minute. */
	public boolean allow(String address) {
		return allow(address, System.currentTimeMillis() / 60_000);
	}

	synchronized boolean allow(String address, long minute) {
		if (minute != currentMinute) {
			// A new minute has started, so forget the old counts.
			tries.clear();
			currentMinute = minute;
		}
		int count = tries.getOrDefault(address, 0) + 1;
		tries.put(address, count);
		return count <= triesPerMinute;
	}
}
