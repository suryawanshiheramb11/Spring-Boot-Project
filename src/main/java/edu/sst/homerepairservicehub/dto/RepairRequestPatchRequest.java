package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.Set;

/**
 * PATCH /api/listings/{id} body. Every field is optional. A field that is
 * absent or explicitly null is left unchanged; a supplied value must be valid.
 */
public record RepairRequestPatchRequest(
		@Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Size(max = 150) String title,
		@Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Size(max = 2000) String description,
		@Size(max = 20) Set<@NotBlank @Size(max = 50) String> tags,
		@Positive Long ownerId) {
}
