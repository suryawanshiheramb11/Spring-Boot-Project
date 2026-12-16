package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.CustomerProfileCreateRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfilePatchRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileReplaceRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional
public class CustomerProfileService {

	private final CustomerProfileRepository profiles;

	public CustomerProfileService(CustomerProfileRepository profiles) {
		this.profiles = profiles;
	}

	public CustomerProfileResponse create(CustomerProfileCreateRequest request) {
		String email = request.email().trim();
		ensureEmailAvailable(email, null);

		CustomerProfile profile = new CustomerProfile();
		profile.setName(request.name().trim());
		profile.setEmail(email);
		profile.setDescription(request.description().trim());
		profile.setTags(TagUtils.normalize(request.tags()));
		return toResponse(save(profile));
	}

	@Transactional(readOnly = true)
	public List<CustomerProfileResponse> findAll() {
		return profiles.findAll(Sort.by("id")).stream().map(CustomerProfileService::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public CustomerProfileResponse findById(Long id) {
		return toResponse(getOrThrow(id));
	}

	public CustomerProfileResponse replace(Long id, CustomerProfileReplaceRequest request) {
		CustomerProfile profile = getOrThrow(id);
		String email = request.email().trim();
		ensureEmailAvailable(email, id);

		profile.setName(request.name().trim());
		profile.setEmail(email);
		profile.setDescription(request.description().trim());
		profile.setTags(TagUtils.normalize(request.tags()));
		return toResponse(save(profile));
	}

	/** Absent or null fields are left unchanged; supplied fields overwrite. */
	public CustomerProfileResponse patch(Long id, CustomerProfilePatchRequest request) {
		CustomerProfile profile = getOrThrow(id);

		if (request.email() != null) {
			String email = request.email().trim();
			ensureEmailAvailable(email, id);
			profile.setEmail(email);
		}
		if (request.name() != null) {
			profile.setName(request.name().trim());
		}
		if (request.description() != null) {
			profile.setDescription(request.description().trim());
		}
		if (request.tags() != null) {
			profile.setTags(TagUtils.normalize(request.tags()));
		}
		return toResponse(save(profile));
	}

	@Transactional(readOnly = true)
	public List<CustomerProfileResponse> searchByTag(String tag) {
		return profiles.findDistinctByTag(TagUtils.requireSearchTag(tag)).stream()
				.map(CustomerProfileService::toResponse).toList();
	}

	// ---------------------------------------------------------------- helpers

	private CustomerProfile getOrThrow(Long id) {
		return profiles.findById(id).orElseThrow(() ->
				new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer profile " + id + " not found"));
	}

	/** 409 when another profile already uses this email (compared ignoring case). */
	private void ensureEmailAvailable(String email, Long selfId) {
		profiles.findByEmailIgnoreCase(email)
				.filter(existing -> !existing.getId().equals(selfId))
				.ifPresent(existing -> {
					throw conflict(email);
				});
	}

	/** The unique column is the final guard if two requests race past the check above. */
	private CustomerProfile save(CustomerProfile profile) {
		try {
			return profiles.saveAndFlush(profile);
		}
		catch (DataIntegrityViolationException ex) {
			throw conflict(profile.getEmail());
		}
	}

	private static ResponseStatusException conflict(String email) {
		return new ResponseStatusException(HttpStatus.CONFLICT, "Contact email already in use: " + email);
	}

	static CustomerProfileResponse toResponse(CustomerProfile profile) {
		return new CustomerProfileResponse(profile.getId(), profile.getName(), profile.getEmail(),
				profile.getDescription(), TagUtils.sorted(profile.getTags()));
	}
}
