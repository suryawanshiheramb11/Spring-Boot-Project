package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.Set;

/** POST /api/listings body. The customer is identified by ownerId (customer ID). */
public record RepairRequestCreateRequest(
		@NotBlank @Size(max = 150) String title,
		@NotBlank @Size(max = 2000) String description,
		@Size(max = 20) Set<@NotBlank @Size(max = 50) String> tags,
		@NotNull @Positive Long ownerId) {
}
