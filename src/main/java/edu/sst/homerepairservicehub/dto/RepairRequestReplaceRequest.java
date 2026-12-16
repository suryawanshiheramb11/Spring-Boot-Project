package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.Set;

/** PUT /api/listings/{id} body. Supplies the full editable state, including the owner. */
public record RepairRequestReplaceRequest(
		@NotBlank @Size(max = 150) String title,
		@NotBlank @Size(max = 2000) String description,
		@NotNull @Size(max = 20) Set<@NotBlank @Size(max = 50) String> tags,
		@NotNull @Positive Long ownerId) {
}
