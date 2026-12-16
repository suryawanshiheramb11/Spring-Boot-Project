package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;

/**
 * PATCH /api/profiles/{id} body. Every field is optional. A field that is
 * absent or explicitly null is left unchanged; a supplied value must be valid.
 */
public record CustomerProfilePatchRequest(
		@Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Size(max = 120) String name,
		@Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Email @Size(max = 254) String email,
		@Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Size(max = 1000) String description,
		@Size(max = 20) Set<@NotBlank @Size(max = 50) String> tags) {
}
