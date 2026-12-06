package com.threadform.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

import javax.imageio.ImageIO;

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
	void registerNormalizesEmailAndStoresProfileAndEncodedPassword() throws Exception {
		when(users.findByEmail("person@example.com")).thenReturn(Optional.empty());
		when(passwords.encode("correct horse battery")).thenReturn("bcrypt-hash");
		when(users.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
		when(tokens.encode(any(JwtEncoderParameters.class))).thenReturn(token("access-token"));

		String profileImage = pngDataUri();
		RegisterRequest request = new RegisterRequest(
				" Person@Example.com ",
				"correct horse battery",
				"Ada",
				"Lovelace",
				"+919876543210",
				"Female",
				new ShippingAddress("10 Main Street", "Apartment 2", "Bengaluru", "Karnataka", "560001", "India"),
				profileImage,
				true);
		AuthResponse response = auth.register(request);

		assertEquals("access-token", response.accessToken());
		assertEquals("person@example.com", response.user().email());
		assertEquals("Ada", response.user().firstName());
		assertEquals("Lovelace", response.user().lastName());
		assertEquals("India", response.user().address().country());
		assertEquals(profileImage, response.user().profileImage());
		assertEquals(36, response.user().id().length());
		verify(users).save(org.mockito.ArgumentMatchers.argThat(user ->
				user.email().equals("person@example.com")
						&& user.passwordHash().equals("bcrypt-hash")
						&& user.address().state().equals("Karnataka")
						&& user.gender().equals("Female")
						&& user.profileImage().equals(profileImage)));
	}

	@Test
	void registerRejectsMissingTermsAcceptance() {
		RegisterRequest request = new RegisterRequest(
				"person@example.com",
				"correct horse battery",
				"Ada",
				"Lovelace",
				"+919876543210",
				null,
				new ShippingAddress("10 Main Street", null, "Bengaluru", "Karnataka", "560001", "India"),
				null,
				false);

		ResponseStatusException exception = assertThrows(
				ResponseStatusException.class,
				() -> auth.register(request));

		assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
		verify(users, never()).save(any());
		verify(passwords, never()).encode(any());
	}

	@Test
	void registerRejectsAnInvalidProfileImage() {
		RegisterRequest request = new RegisterRequest(
				"person@example.com",
				"correct horse battery",
				"Ada",
				"Lovelace",
				"+919876543210",
				null,
				new ShippingAddress("10 Main Street", null, "Bengaluru", "Karnataka", "560001", "India"),
				"data:image/png;base64,ZmFrZQ==",
				true);

		ResponseStatusException exception = assertThrows(
				ResponseStatusException.class,
				() -> auth.register(request));

		assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
		verify(users, never()).save(any());
	}

	@Test
	void registerRejectsAnExistingEmail() {
		when(users.findByEmail("person@example.com"))
				.thenReturn(Optional.of(user("id")));

		ResponseStatusException exception = assertThrows(
				ResponseStatusException.class,
				() -> auth.register(registration("Person@example.com")));

		assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
		verify(users, never()).save(any());
		verify(passwords, never()).encode(any());
	}

	@Test
	void registerRejectsAStateOutsideTheSupportedIndianRegions() {
		RegisterRequest request = new RegisterRequest(
				"person@example.com",
				"correct horse battery",
				"Ada",
				"Lovelace",
				"+919876543210",
				null,
				new ShippingAddress("10 Main Street", null, "Bengaluru", "California", "560001", "India"),
				null,
				true);

		ResponseStatusException exception = assertThrows(
				ResponseStatusException.class,
				() -> auth.register(request));

		assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
		verify(users, never()).save(any());
	}

	@Test
	void loginDoesNotRevealWhetherEmailExistsWhenPasswordIsWrong() {
		when(users.findByEmail("person@example.com")).thenReturn(Optional.of(user(UUID.randomUUID().toString())));
		when(passwords.matches("wrong password", "bcrypt-hash")).thenReturn(false);

		ResponseStatusException exception = assertThrows(
				ResponseStatusException.class,
				() -> auth.login(new LoginRequest("person@example.com", "wrong password")));

		assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
		verify(tokens, never()).encode(any());
	}

	@Test
	void updateCurrentUserChangesProfileFieldsAndImageWithoutChangingCredentials() throws Exception {
		when(users.findById("account-id")).thenReturn(Optional.of(user("account-id")));
		when(users.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
		String profileImage = pngDataUri();

		AuthUser updated = auth.updateCurrentUser(
				jwtFor("account-id"),
				new UpdateProfileRequest(
						" Grace ",
						"Hopper",
						"+1 (555) 010-1234",
						"Prefer not to say",
						new ShippingAddress(" 20 Main Street ", null, " Bengaluru ", "Karnataka", "560001", "India"),
						profileImage));

		assertEquals("Grace", updated.firstName());
		assertEquals("Hopper", updated.lastName());
		assertEquals("+1 (555) 010-1234", updated.phone());
		assertEquals("Prefer not to say", updated.gender());
		assertEquals("20 Main Street", updated.address().addressLine1());
		assertEquals(profileImage, updated.profileImage());
		verify(users).save(org.mockito.ArgumentMatchers.argThat(saved ->
				saved.id().equals("account-id")
						&& saved.email().equals("person@example.com")
						&& saved.passwordHash().equals("bcrypt-hash")
						&& saved.firstName().equals("Grace")));
	}

	@Test
	void updateCurrentUserRejectsAnUnsupportedRegion() {
		when(users.findById("account-id")).thenReturn(Optional.of(user("account-id")));

		ResponseStatusException exception = assertThrows(
				ResponseStatusException.class,
				() -> auth.updateCurrentUser(
						jwtFor("account-id"),
						new UpdateProfileRequest(
								"Ada",
								"Lovelace",
								"+919876543210",
								null,
								new ShippingAddress("10 Main Street", null, "Bengaluru", "California", "560001", "India"),
								null)));

		assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
		verify(users, never()).save(any());
	}

	@Test
	void updateCurrentUserRejectsAnAccountThatNoLongerExists() {
		when(users.findById("missing-id")).thenReturn(Optional.empty());

		ResponseStatusException exception = assertThrows(
				ResponseStatusException.class,
				() -> auth.updateCurrentUser(
						jwtFor("missing-id"),
						new UpdateProfileRequest(
								"Ada",
								"Lovelace",
								"+919876543210",
								null,
								new ShippingAddress("10 Main Street", null, "Bengaluru", "Karnataka", "560001", "India"),
								null)));

		assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
		verify(users, never()).save(any());
	}

	private RegisterRequest registration(String email) {
		return new RegisterRequest(
				email,
				"correct horse battery",
				"Ada",
				"Lovelace",
				"+919876543210",
				"Female",
				new ShippingAddress("10 Main Street", "Apartment 2", "Bengaluru", "Karnataka", "560001", "India"),
				null,
				true);
	}

	private UserDocument user(String id) {
		return new UserDocument(
				id,
				"person@example.com",
				"bcrypt-hash",
				"Ada",
				"Lovelace",
				"+919876543210",
				null,
				new ShippingAddress("10 Main Street", null, "Bengaluru", "Karnataka", "560001", "India"),
				null,
				Instant.now());
	}

	private String pngDataUri() throws Exception {
		BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
		ByteArrayOutputStream output = new ByteArrayOutputStream();
		ImageIO.write(image, "png", output);
		return "data:image/png;base64," + Base64.getEncoder().encodeToString(output.toByteArray());
	}

	private Jwt token(String value) {
		return Jwt.withTokenValue(value)
				.header("alg", "HS256")
				.issuedAt(Instant.now())
				.expiresAt(Instant.now().plusSeconds(3600))
				.subject(UUID.randomUUID().toString())
				.build();
	}

	private Jwt jwtFor(String subject) {
		return Jwt.withTokenValue("access-token")
				.header("alg", "HS256")
				.subject(subject)
				.build();
	}
}
