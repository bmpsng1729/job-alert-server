package com.jobalert.server.adapter.in.web;

import com.jobalert.server.adapter.in.web.security.SessionTokens;
import com.jobalert.server.domain.model.User;
import com.jobalert.server.service.port.out.AdminRepository;
import com.jobalert.server.service.port.out.UserRepository;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.util.WebUtils;

/** Every route needs a login unless it is listed in PUBLIC_ROUTES. Routes under /admin also need an admin. */
@Configuration
public class SecurityConfig {

	private static final List<String> PUBLIC_ROUTES = List.of(
			"/auth/google", "/auth/logout", "/health", "/letter",
			"/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs", "/v3/api-docs/**");

	private static final String ADMIN_ROLE = "ADMIN";

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, SessionTokens sessions, UserRepository users,
			AdminRepository admins)
			throws Exception {
		RequestMatcher publicRoutes = new OrRequestMatcher(PUBLIC_ROUTES.stream()
				.<RequestMatcher>map(PathPatternRequestMatcher.withDefaults()::matcher)
				.toList());
		AuthenticationEntryPoint notSignedIn = (request, response, e) -> {
			response.setStatus(401);
			response.setContentType(MediaType.APPLICATION_JSON_VALUE);
			response.getWriter().write("{\"error\":\"Please sign in.\"}");
		};
		AccessDeniedHandler notAllowed = (request, response, e) -> {
			response.setStatus(403);
			response.setContentType(MediaType.APPLICATION_JSON_VALUE);
			response.getWriter().write("{\"error\":\"Only admins can do this.\"}");
		};

		return http
				.cors(Customizer.withDefaults())
				// No CSRF token needed: the cookie is SameSite=Lax and CORS refuses other origins.
				// So GET routes must never change data.
				.csrf(csrf -> csrf.disable())
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.logout(logout -> logout.disable())
				.authorizeHttpRequests(requests -> requests
						.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
						.requestMatchers(publicRoutes).permitAll()
						.requestMatchers(PathPatternRequestMatcher.withDefaults().matcher("/admin/**")).hasRole(ADMIN_ROLE)
						.anyRequest().authenticated())
				.oauth2ResourceServer(server -> server
						// Public routes ignore the cookie, so an expired one cannot block signing in again.
						.bearerTokenResolver(request -> publicRoutes.matches(request) ? null : sessionToken(request))
						.authenticationEntryPoint(notSignedIn)
						.jwt(jwt -> jwt.decoder(sessions.decoder()).jwtAuthenticationConverter(loadUser(sessions, users, admins))))
				.exceptionHandling(errors -> errors
						.authenticationEntryPoint(notSignedIn)
						.accessDeniedHandler(notAllowed))
				.build();
	}

	private static String sessionToken(HttpServletRequest request) {
		Cookie cookie = WebUtils.getCookie(request, SessionTokens.COOKIE_NAME);
		return cookie == null || cookie.getValue().isBlank() ? null : cookie.getValue();
	}

	/** Reads the user on every request, so blocking an account or removing an admin takes effect at once. */
	private static Converter<Jwt, AbstractAuthenticationToken> loadUser(SessionTokens sessions, UserRepository users,
			AdminRepository admins) {
		return jwt -> {
			if (!sessions.isCurrent(jwt)) {
				throw new InvalidBearerTokenException("This login has ended");
			}
			User user = users.findById(Long.valueOf(jwt.getSubject()))
					.filter(found -> !found.isBlocked())
					.orElseThrow(() -> new InvalidBearerTokenException("Account is not available"));
			List<GrantedAuthority> roles = new ArrayList<>();
			if (admins.findByEmail(user.getEmail()).isPresent()) {
				roles.add(new SimpleGrantedAuthority("ROLE_" + ADMIN_ROLE));
			}
			return UsernamePasswordAuthenticationToken.authenticated(user, null, roles);
		};
	}
}
