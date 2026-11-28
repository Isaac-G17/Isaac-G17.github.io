package dev.isaacguzman.portfolio.auth.infrastructure;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

public class AdminTokens {

	public static final Duration LIFETIME = Duration.ofMinutes(30);
	private static final String ISSUER = "portfolio-admin";

	private final Clock clock;
	private final NimbusJwtEncoder encoder;
	private final NimbusJwtDecoder decoder;

	public AdminTokens(String base64Secret, String username, Clock clock) {
		byte[] secret = Base64.getDecoder().decode(base64Secret);
		if (secret.length < 32) {
			throw new IllegalArgumentException("La clave JWT debe contener al menos 32 bytes aleatorios codificados en Base64");
		}
		var key = new SecretKeySpec(secret, "HmacSHA256");
		this.clock = clock;
		this.encoder = NimbusJwtEncoder.withSecretKey(key).algorithm(MacAlgorithm.HS256).build();
		this.decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();

		var timestampValidator = new JwtTimestampValidator(Duration.ZERO);
		timestampValidator.setClock(clock);
		decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
				new JwtIssuerValidator(ISSUER),
				new JwtClaimValidator<String>("sub", username::equals),
				new JwtClaimValidator<Instant>("exp", expiration -> expiration != null),
				timestampValidator));
	}

	public String issue(String username) {
		Instant now = clock.instant();
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuer(ISSUER)
				.subject(username)
				.issuedAt(now)
				.expiresAt(now.plus(LIFETIME))
				.build();
		return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
				.getTokenValue();
	}

	public String validate(String token) {
		return decoder.decode(token).getSubject();
	}
}
