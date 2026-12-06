package com.threadform.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
		@NotBlank @Size(max = 80) String firstName,
		@NotBlank @Size(max = 80) String lastName,
		@NotBlank @Pattern(regexp = "^[+0-9() .-]{7,20}$") String phone,
		@Pattern(regexp = "^(Female|Male|Prefer not to say)?$") String gender,
		@NotNull @Valid ShippingAddress address,
		@Size(max = 1_400_000) String profileImage) {
}
