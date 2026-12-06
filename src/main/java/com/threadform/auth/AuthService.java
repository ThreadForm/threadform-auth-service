package com.threadform.auth;

import java.time.Instant;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.UUID;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

	private static final long TOKEN_TTL_SECONDS = 3600;
	private static final Set<String> INDIAN_STATES_AND_TERRITORIES = Set.of(
			"Andhra Pradesh", "Arunachal Pradesh", "Assam", "Bihar", "Chhattisgarh",
			"Goa", "Gujarat", "Haryana", "Himachal Pradesh", "Jharkhand", "Karnataka",
			"Kerala", "Madhya Pradesh", "Maharashtra", "Manipur", "Meghalaya", "Mizoram",
			"Nagaland", "Odisha", "Punjab", "Rajasthan", "Sikkim", "Tamil Nadu",
			"Telangana", "Tripura", "Uttar Pradesh", "Uttarakhand", "West Bengal",
			"Andaman and Nicobar Islands", "Chandigarh", "Dadra and Nagar Haveli and Daman and Diu",
			"Delhi", "Jammu and Kashmir", "Ladakh", "Lakshadweep", "Puducherry");

	private final UserRepository users;
	private final PasswordEncoder passwordEncoder;
	private final JwtEncoder jwtEncoder;

	public AuthService(UserRepository users, PasswordEncoder passwordEncoder, JwtEncoder jwtEncoder) {
		this.users = users;
		this.passwordEncoder = passwordEncoder;
		this.jwtEncoder = jwtEncoder;
	}

	public AuthResponse register(RegisterRequest request) {
		if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be at most 72 UTF-8 bytes.");
		}
		if (!request.termsAccepted()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You must accept the terms and conditions.");
		}
		if (!INDIAN_STATES_AND_TERRITORIES.contains(request.address().state().trim())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select a valid Indian state or union territory.");
		}
		String profileImage = ProfileImageValidator.validate(request.profileImage());
		String email = normalizeEmail(request.email());
		if (users.findByEmail(email).isPresent()) {
			throw emailAlreadyRegistered();
		}

		UserDocument user = new UserDocument(
				UUID.randomUUID().toString(),
				email,
				passwordEncoder.encode(request.password()),
				request.firstName().trim(),
				request.lastName().trim(),
				request.phone().trim(),
				normalizeOptional(request.gender()),
				normalizeAddress(request.address()),
				profileImage,
				Instant.now());
		try {
			return issueToken(users.save(user));
		}
		catch (DuplicateKeyException exception) {
			throw emailAlreadyRegistered();
		}
	}

	public AuthResponse login(LoginRequest request) {
		String email = normalizeEmail(request.email());
		UserDocument user = users.findByEmail(email)
				.filter(candidate -> passwordEncoder.matches(request.password(), candidate.passwordHash()))
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password."));
		return issueToken(user);
	}

	public AuthUser currentUser(Jwt jwt) {
		UserDocument user = users.findById(jwt.getSubject())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account no longer exists."));
		return toAuthUser(user);
	}

	public AuthUser updateCurrentUser(Jwt jwt, UpdateProfileRequest request) {
		UserDocument current = users.findById(jwt.getSubject())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account no longer exists."));
		if (!INDIAN_STATES_AND_TERRITORIES.contains(request.address().state().trim())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select a valid Indian state or union territory.");
		}
		UserDocument updated = new UserDocument(
				current.id(),
				current.email(),
				current.passwordHash(),
				request.firstName().trim(),
				request.lastName().trim(),
				request.phone().trim(),
				normalizeOptional(request.gender()),
				normalizeAddress(request.address()),
				request.profileImage() == null
						? current.profileImage()
						: ProfileImageValidator.validate(request.profileImage()),
				current.createdAt());
		return toAuthUser(users.save(updated));
	}

	private AuthResponse issueToken(UserDocument user) {
		Instant issuedAt = Instant.now();
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuer("threadform-auth")
				.issuedAt(issuedAt)
				.expiresAt(issuedAt.plusSeconds(TOKEN_TTL_SECONDS))
				.subject(user.id())
				.claim("email", user.email())
				.build();
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
		return new AuthResponse(token, "Bearer", TOKEN_TTL_SECONDS, toAuthUser(user));
	}

	private AuthUser toAuthUser(UserDocument user) {
		return new AuthUser(
				user.id(),
				user.email(),
				user.firstName(),
				user.lastName(),
				user.phone(),
				user.gender(),
				user.address(),
				user.profileImage());
	}

	private ShippingAddress normalizeAddress(ShippingAddress address) {
		return new ShippingAddress(
				address.addressLine1().trim(),
				normalizeOptional(address.addressLine2()),
				address.city().trim(),
				address.state().trim(),
				address.postalCode().trim(),
				address.country().trim());
	}

	private String normalizeOptional(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}

	private String normalizeEmail(String email) {
		return email.trim().toLowerCase(java.util.Locale.ROOT);
	}

	private ResponseStatusException emailAlreadyRegistered() {
		return new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists.");
	}
}
