package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.RepairRequestCreateRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestPatchRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestReplaceRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.entity.RepairRequest;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.List;

@Service
@Transactional
public class RepairRequestService {

	private final RepairRequestRepository requests;
	private final CustomerProfileRepository profiles;

	public RepairRequestService(RepairRequestRepository requests, CustomerProfileRepository profiles) {
		this.requests = requests;
		this.profiles = profiles;
	}

	public RepairRequestResponse create(RepairRequestCreateRequest request) {
		RepairRequest entity = new RepairRequest();
		entity.setTitle(request.title().trim());
		entity.setDescription(request.description().trim());
		entity.setTags(TagUtils.normalize(request.tags()));
		entity.setOwner(getOwnerOrThrow(request.ownerId()));
		return toResponse(requests.save(entity));
	}

	@Transactional(readOnly = true)
	public List<RepairRequestResponse> findAll() {
		return requests.findAll(Sort.by("id")).stream().map(RepairRequestService::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public RepairRequestResponse findById(Long id) {
		return toResponse(getOrThrow(id));
	}

	public RepairRequestResponse replace(Long id, RepairRequestReplaceRequest request) {
		RepairRequest entity = getOrThrow(id);
		entity.setTitle(request.title().trim());
		entity.setDescription(request.description().trim());
		entity.setTags(TagUtils.normalize(request.tags()));
		entity.setOwner(getOwnerOrThrow(request.ownerId()));
		return toResponse(requests.save(entity));
	}

	/** Absent or null fields are left unchanged; supplied fields overwrite. */
	public RepairRequestResponse patch(Long id, RepairRequestPatchRequest request) {
		RepairRequest entity = getOrThrow(id);

		if (request.title() != null) {
			entity.setTitle(request.title().trim());
		}
		if (request.description() != null) {
			entity.setDescription(request.description().trim());
		}
		if (request.tags() != null) {
			entity.setTags(TagUtils.normalize(request.tags()));
		}
		if (request.ownerId() != null) {
			entity.setOwner(getOwnerOrThrow(request.ownerId()));
		}
		return toResponse(requests.save(entity));
	}

	@Transactional(readOnly = true)
	public List<RepairRequestResponse> searchByTag(String tag) {
		return requests.findDistinctByTag(TagUtils.requireSearchTag(tag)).stream()
				.map(RepairRequestService::toResponse).toList();
	}

	/** 404 for an unknown owner; an existing owner with no requests gives an empty list. */
	@Transactional(readOnly = true)
	public List<RepairRequestResponse> findByOwnerId(Long ownerId) {
		if (!profiles.existsById(ownerId)) {
			throw ownerNotFound(ownerId);
		}
		return requests.findByOwner_Id(ownerId).stream()
				.sorted(Comparator.comparing(RepairRequest::getId))
				.map(RepairRequestService::toResponse).toList();
	}

	// ---------------------------------------------------------------- helpers

	private RepairRequest getOrThrow(Long id) {
		return requests.findById(id).orElseThrow(() ->
				new ResponseStatusException(HttpStatus.NOT_FOUND, "Repair request " + id + " not found"));
	}

	private CustomerProfile getOwnerOrThrow(Long ownerId) {
		return profiles.findById(ownerId).orElseThrow(() -> ownerNotFound(ownerId));
	}

	private static ResponseStatusException ownerNotFound(Long ownerId) {
		return new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer profile " + ownerId + " not found");
	}

	static RepairRequestResponse toResponse(RepairRequest request) {
		return new RepairRequestResponse(request.getId(), request.getTitle(), request.getDescription(),
				TagUtils.sorted(request.getTags()), request.getOwner().getId());
	}
}
