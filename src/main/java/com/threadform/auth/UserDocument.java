package com.threadform.auth;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("users")
public record UserDocument(
		@Id String id,
		String email,
		String passwordHash,
		String firstName,
		String lastName,
		String phone,
		String gender,
		ShippingAddress address,
		String profileImage,
		Instant createdAt) {
}
