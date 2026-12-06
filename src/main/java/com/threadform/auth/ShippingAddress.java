package com.threadform.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ShippingAddress(
		@NotBlank @Size(max = 160) String addressLine1,
		@Size(max = 160) String addressLine2,
		@NotBlank @Size(max = 100) String city,
		@NotBlank @Size(max = 80) String state,
		@NotBlank @Pattern(regexp = "^[1-9][0-9]{5}$") String postalCode,
		@NotBlank @Pattern(regexp = "^India$") String country) {
}
