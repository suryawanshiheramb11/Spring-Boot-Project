package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Set;

/** POST /api/profiles body. Tags are optional and default to none. */
public record CustomerProfileCreateRequest(
		@NotBlank @Size(max = 120) String name,
		@NotBlank @Email @Size(max = 254) String email,
		@NotBlank @Size(max = 1000) String description,
		@Size(max = 20) Set<@NotBlank @Size(max = 50) String> tags) {
}
