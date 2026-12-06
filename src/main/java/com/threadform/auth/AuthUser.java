package com.threadform.auth;

public record AuthUser(
		String id,
		String email,
		String firstName,
		String lastName,
		String phone,
		String gender,
		ShippingAddress address,
		String profileImage) {
}
