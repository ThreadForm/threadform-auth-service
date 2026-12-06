package com.threadform.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record RegisterRequest(
		@NotBlank @Email @Size(max = 254) String email,
		@NotBlank @Size(min = 8, max = 72) String password,
		@NotBlank @Size(max = 80) String firstName,
		@NotBlank @Size(max = 80) String lastName,
		@NotBlank @Pattern(regexp = "^[+0-9() .-]{7,20}$") String phone,
		@Pattern(regexp = "^(Female|Male|Prefer not to say)?$") String gender,
		@NotNull @Valid ShippingAddress address,
		@Size(max = 1_400_000) String profileImage,
		@AssertTrue(message = "You must accept the terms and conditions.") boolean termsAccepted) {
}
