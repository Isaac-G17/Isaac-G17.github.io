package dev.isaacguzman.portfolio.auth.domain;

public final class AdminUser {

	private final String username;
	private final String passwordHash;

	public AdminUser(String username, String passwordHash) {
		if (username.isBlank() || !passwordHash.matches("\\$2[aby]\\$(0[4-9]|[12][0-9]|3[01])\\$[./A-Za-z0-9]{53}")) {
			throw new IllegalArgumentException("Configura un usuario administrador y un hash BCrypt válido");
		}
		this.username = username;
		this.passwordHash = passwordHash;
	}

	public String username() {
		return username;
	}

	public String passwordHash() {
		return passwordHash;
	}
}
