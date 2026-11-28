package dev.isaacguzman.portfolio.auth.infrastructure;

import java.time.Clock;

import dev.isaacguzman.portfolio.auth.application.LoginService;
import dev.isaacguzman.portfolio.auth.domain.AdminUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "app.auth.enabled", havingValue = "true")
class AdminAuthConfig {

	@Bean
	AdminUser adminUser(@Value("${app.auth.username}") String username,
			@Value("${app.auth.password-hash}") String passwordHash) {
		return new AdminUser(username, passwordHash);
	}

	@Bean
	LoginService loginService(AdminUser admin) {
		return new LoginService(admin, new BCryptPasswordEncoder());
	}

	@Bean
	AdminTokens adminTokens(@Value("${app.auth.jwt-secret}") String secret, AdminUser admin, Clock clock) {
		return new AdminTokens(secret, admin.username(), clock);
	}
}
