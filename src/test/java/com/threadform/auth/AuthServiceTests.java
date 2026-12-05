package com.threadform.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.server.ResponseStatusException;

class AuthServiceTests {

	private final UserRepository users = mock(UserRepository.class);
	private final PasswordEncoder passwords = mock(PasswordEncoder.class);
	private final JwtEncoder tokens = mock(JwtEncoder.class);
	private final AuthService auth = new AuthService(users, passwords, tokens);

	@Test
	void registerNormalizesEmailAndStoresOnlyEncodedPassword() {
		when(users.findByEmail("person@example.com")).thenReturn(Optional.empty());
		when(passwords.encode("correct horse battery")).thenReturn("bcrypt-hash");
		when(users.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
		when(tokens.encode(any(JwtEncoderParameters.class))).thenReturn(token("access-token"));

		AuthResponse response = auth.register(new RegisterRequest(" Person@Example.com ", "correct horse battery"));

		assertEquals("access-token", response.accessToken());
		assertEquals("person@example.com", response.user().email());
		assertEquals(36, response.user().id().length());
		verify(users).save(org.mockito.ArgumentMatchers.argThat(user ->
				user.email().equals("person@example.com") && user.passwordHash().equals("bcrypt-hash")));
	}

	@Test
	void registerRejectsAnExistingEmail() {
		when(users.findByEmail("person@example.com"))
				.thenReturn(Optional.of(new UserDocument("id", "person@example.com", "hash", Instant.now())));

		ResponseStatusException exception = assertThrows(
				ResponseStatusException.class,
				() -> auth.register(new RegisterRequest("Person@example.com", "correct horse battery")));

		assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
		verify(users, never()).save(any());
		verify(passwords, never()).encode(any());
	}

	@Test
	void loginDoesNotRevealWhetherEmailExistsWhenPasswordIsWrong() {
		UserDocument user = new UserDocument(
				UUID.randomUUID().toString(),
				"person@example.com",
				"bcrypt-hash",
				Instant.now());
		when(users.findByEmail("person@example.com")).thenReturn(Optional.of(user));
		when(passwords.matches("wrong password", "bcrypt-hash")).thenReturn(false);

		ResponseStatusException exception = assertThrows(
				ResponseStatusException.class,
				() -> auth.login(new LoginRequest("person@example.com", "wrong password")));

		assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
		verify(tokens, never()).encode(any());
	}

	private Jwt token(String value) {
		return Jwt.withTokenValue(value)
				.header("alg", "HS256")
				.issuedAt(Instant.now())
				.expiresAt(Instant.now().plusSeconds(3600))
				.subject(UUID.randomUUID().toString())
				.build();
	}
}
