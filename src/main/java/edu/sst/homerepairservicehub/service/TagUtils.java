package edu.sst.homerepairservicehub.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Small helpers shared by both services for handling tags. */
final class TagUtils {

	private TagUtils() {
	}

	/** Trims tags and drops case-insensitive duplicates, keeping the first spelling. */
	static Set<String> normalize(Collection<String> tags) {
		Map<String, String> unique = new LinkedHashMap<>();
		if (tags != null) {
			for (String tag : tags) {
				if (tag != null && !tag.isBlank()) {
					unique.putIfAbsent(tag.trim().toLowerCase(Locale.ROOT), tag.trim());
				}
			}
		}
		return new LinkedHashSet<>(unique.values());
	}

	/** Search input must be a non-blank tag; blank or missing input is a 400. */
	static String requireSearchTag(String tag) {
		if (tag == null || tag.isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Query parameter 'tag' must not be blank");
		}
		return tag.trim();
	}

	/** Tags in a stable, case-insensitive alphabetical order for responses. */
	static List<String> sorted(Collection<String> tags) {
		return tags.stream().sorted(String.CASE_INSENSITIVE_ORDER).toList();
	}
}
