package dev.isaacguzman.portfolio.auth.infrastructure.in.web;

import java.time.Duration;

import dev.isaacguzman.portfolio.auth.application.LoginService;
import dev.isaacguzman.portfolio.auth.infrastructure.AdminTokens;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@ConditionalOnProperty(name = "app.auth.enabled", havingValue = "true")
class AdminAuthController {

	private final LoginService login;
	private final AdminTokens tokens;

	AdminAuthController(LoginService login, AdminTokens tokens) {
		this.login = login;
		this.tokens = tokens;
	}

	@PostMapping(path = "/login", consumes = MediaType.APPLICATION_JSON_VALUE)
	ResponseEntity<Void> login(@Valid @RequestBody LoginRequest request) {
		if (!login.authenticate(request.username(), request.password())) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).cacheControl(CacheControl.noStore()).build();
		}
		return withCookie(tokens.issue(request.username()), AdminTokens.LIFETIME);
	}

	@PostMapping(path = "/logout", headers = "Content-Type=application/json")
	ResponseEntity<Void> logout() {
		return withCookie("", Duration.ZERO);
	}

	private ResponseEntity<Void> withCookie(String value, Duration maxAge) {
		ResponseCookie cookie = ResponseCookie.from("admin_session", value)
				.httpOnly(true)
				.secure(true)
				.sameSite("Strict")
				.path("/api/admin")
				.maxAge(maxAge)
				.build();
		return ResponseEntity.noContent()
				.header(HttpHeaders.SET_COOKIE, cookie.toString())
				.cacheControl(CacheControl.noStore())
				.build();
	}

	record LoginRequest(@NotBlank @Size(max = 128) String username, @NotBlank @Size(max = 72) String password) {}
}
