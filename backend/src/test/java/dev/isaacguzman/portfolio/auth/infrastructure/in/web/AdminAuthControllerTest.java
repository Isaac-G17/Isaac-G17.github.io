package dev.isaacguzman.portfolio.auth.infrastructure.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;

import dev.isaacguzman.portfolio.auth.application.LoginService;
import dev.isaacguzman.portfolio.auth.domain.AdminUser;
import dev.isaacguzman.portfolio.auth.infrastructure.AdminTokens;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class AdminAuthControllerTest {

	private static final String TEST_SECRET = Base64.getEncoder().encodeToString(new byte[32]);
	private static final String USERNAME = "admin";
	private static final Instant NOW = Instant.parse("2026-01-01T12:00:00Z");

	private final AdminTokens tokens = new AdminTokens(TEST_SECRET, USERNAME, Clock.fixed(NOW, ZoneOffset.UTC));
	private MockMvc mvc;

	@BeforeEach
	void setUp() {
		var encoder = new BCryptPasswordEncoder(4);
		var admin = new AdminUser(USERNAME, encoder.encode("clave-de-prueba"));
		mvc = MockMvcBuilders.standaloneSetup(new AdminAuthController(new LoginService(admin, encoder), tokens))
				.build();
	}

	@Test
	void loginReturnsSignedTokenOnlyInSecureCookie() throws Exception {
		String cookie = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"username":"admin","password":"clave-de-prueba"}
								"""))
				.andExpect(status().isNoContent())
				.andExpect(content().string(""))
				.andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
				.andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("HttpOnly")))
				.andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Secure")))
				.andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("SameSite=Strict")))
				.andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Path=/api/admin")))
				.andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Max-Age=1800")))
				.andReturn().getResponse().getHeader(HttpHeaders.SET_COOKIE);

		assertThat(cookie).startsWith("admin_session=");
		assertThat(tokens.validate(cookie.substring("admin_session=".length(), cookie.indexOf(';'))))
				.isEqualTo(USERNAME);
	}

	@Test
	void invalidCredentialsNeverSetACookie() throws Exception {
		for (String payload : new String[] {
				"{\"username\":\"admin\",\"password\":\"incorrecta\"}",
				"{\"username\":\"otro\",\"password\":\"clave-de-prueba\"}"
		}) {
			mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(payload))
					.andExpect(status().isUnauthorized())
					.andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));
		}
	}

	@Test
	void logoutExpiresTheSameCookie() throws Exception {
		mvc.perform(post("/api/auth/logout").contentType(MediaType.APPLICATION_JSON))
				.andExpect(status().isNoContent())
				.andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("admin_session=; Path=/api/admin")))
				.andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Max-Age=0")));
	}

	@Test
	void validationRejectsExpiredTokensAndInvalidSignatures() {
		String token = tokens.issue(USERNAME);
		var expired = new AdminTokens(TEST_SECRET, USERNAME,
				Clock.fixed(NOW.plus(AdminTokens.LIFETIME).plusSeconds(1), ZoneOffset.UTC));
		byte[] otherKey = new byte[32];
		otherKey[0] = 1;
		var wrongKey = new AdminTokens(Base64.getEncoder().encodeToString(otherKey), USERNAME,
				Clock.fixed(NOW, ZoneOffset.UTC));

		assertThatThrownBy(() -> expired.validate(token)).isInstanceOf(JwtException.class);
		assertThatThrownBy(() -> wrongKey.validate(token)).isInstanceOf(JwtException.class);
	}
}
