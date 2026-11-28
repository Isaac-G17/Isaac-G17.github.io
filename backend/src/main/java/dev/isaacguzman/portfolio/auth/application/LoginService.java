package dev.isaacguzman.portfolio.auth.application;

import java.nio.charset.StandardCharsets;

import dev.isaacguzman.portfolio.auth.domain.AdminUser;
import org.springframework.security.crypto.password.PasswordEncoder;

public class LoginService {

	private final AdminUser admin;
	private final PasswordEncoder passwords;

	public LoginService(AdminUser admin, PasswordEncoder passwords) {
		this.admin = admin;
		this.passwords = passwords;
	}

	public boolean authenticate(String username, String password) {
		if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
			return false;
		}
		// Verifica el hash incluso cuando el nombre no coincide.
		return passwords.matches(password, admin.passwordHash()) && admin.username().equals(username);
	}
}
