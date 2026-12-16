package edu.sst.homerepairservicehub;

import com.jayway.jsonpath.JsonPath;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** End-to-end checks of both modules through the real controllers, services and JPA repositories. */
@SpringBootTest
@AutoConfigureMockMvc
class HomeRepairServiceHubApiTests {

	@Autowired
	MockMvc mvc;
	@Autowired
	RepairRequestRepository requests;
	@Autowired
	CustomerProfileRepository profiles;

	@BeforeEach
	void clean() {
		requests.deleteAll();
		profiles.deleteAll();
	}

	// ------------------------------------------------------------ helpers

	private ResultActions send(MockHttpServletRequestBuilder builder, String json) throws Exception {
		return mvc.perform(builder.contentType(MediaType.APPLICATION_JSON).content(json));
	}

	private long createProfile(String name, String email, String description, String tagsJson) throws Exception {
		String body = send(post("/api/profiles"), """
				{"name":"%s","email":"%s","description":"%s","tags":%s}""".formatted(name, email, description, tagsJson))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return ((Number) JsonPath.read(body, "$.id")).longValue();
	}

	private long createRequest(long ownerId, String title, String description, String tagsJson) throws Exception {
		String body = send(post("/api/listings"), """
				{"title":"%s","description":"%s","tags":%s,"ownerId":%d}"""
				.formatted(title, description, tagsJson, ownerId))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return ((Number) JsonPath.read(body, "$.id")).longValue();
	}

	private long samPatel() throws Exception {
		return createProfile("Sam Patel", "sam@example.test", "Customer in North District", "[\"north-district\"]");
	}

	// ------------------------------------------------------------ sample walkthrough

	@Test
	void sampleWalkthrough() throws Exception {
		long customerId = samPatel();
		long requestId = createRequest(customerId, "Leaking kitchen tap", "Kitchen tap leaks at the base",
				"[\"plumbing\"]");

		mvc.perform(get("/api/profiles/search").param("tag", "north-district"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].id").value(customerId))
				.andExpect(jsonPath("$[0].name").value("Sam Patel"));

		mvc.perform(get("/api/listings/search").param("tag", "plumbing"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].id").value(requestId))
				.andExpect(jsonPath("$[0].ownerId").value(customerId));

		mvc.perform(get("/api/listings/by-owner/" + customerId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].title").value("Leaking kitchen tap"));
	}

	@Test
	void responsesContainDtoFieldsOnly() throws Exception {
		long customerId = samPatel();
		long requestId = createRequest(customerId, "Leaking kitchen tap", "Kitchen tap leaks at the base",
				"[\"plumbing\"]");

		mvc.perform(get("/api/profiles/" + customerId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(customerId))
				.andExpect(jsonPath("$.email").value("sam@example.test"))
				.andExpect(jsonPath("$.description").value("Customer in North District"))
				.andExpect(jsonPath("$.tags[0]").value("north-district"));

		mvc.perform(get("/api/listings/" + requestId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.ownerId").value(customerId))
				.andExpect(jsonPath("$.owner").doesNotExist());

		mvc.perform(get("/api/profiles")).andExpect(jsonPath("$", hasSize(1)));
		mvc.perform(get("/api/listings")).andExpect(jsonPath("$", hasSize(1)));
	}

	// ------------------------------------------------------------ PUT / PATCH

	@Test
	void putReplacesTheFullEditableState() throws Exception {
		long customerId = samPatel();
		long requestId = createRequest(customerId, "Leaking kitchen tap", "Kitchen tap leaks at the base",
				"[\"plumbing\"]");
		long otherId = createProfile("Ria Shah", "ria@example.test", "Customer in South District", "[]");

		send(put("/api/profiles/" + customerId), """
				{"name":"Samir Patel","email":"samir@example.test","description":"Customer in East District",
				 "tags":["east-district"]}""")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(customerId))
				.andExpect(jsonPath("$.name").value("Samir Patel"))
				.andExpect(jsonPath("$.tags", contains("east-district")));

		send(put("/api/listings/" + requestId), """
				{"title":"Dripping bath tap","description":"Bath tap drips","tags":["plumbing","bathroom"],
				 "ownerId":%d}""".formatted(otherId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(requestId))
				.andExpect(jsonPath("$.ownerId").value(otherId))
				.andExpect(jsonPath("$.tags", contains("bathroom", "plumbing")));

		// PUT without a required field is rejected
		send(put("/api/profiles/" + customerId), """
				{"name":"Samir Patel","email":"samir@example.test","description":"x"}""")
				.andExpect(status().isBadRequest());
	}

	@Test
	void patchChangesOnlySuppliedFieldsAndTreatsNullAsUnchanged() throws Exception {
		long customerId = samPatel();

		send(patch("/api/profiles/" + customerId), "{\"description\":\"Customer in North and East District\"}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.description").value("Customer in North and East District"))
				.andExpect(jsonPath("$.name").value("Sam Patel"))
				.andExpect(jsonPath("$.email").value("sam@example.test"))
				.andExpect(jsonPath("$.tags", contains("north-district")));

		// explicit null is the same as absent: nothing changes, nothing is erased
		send(patch("/api/profiles/" + customerId), "{\"name\":null,\"tags\":null}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Sam Patel"))
				.andExpect(jsonPath("$.tags", contains("north-district")));

		// an empty array is a supplied value and clears the tags
		send(patch("/api/profiles/" + customerId), "{\"tags\":[]}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.tags", hasSize(0)));

		long requestId = createRequest(customerId, "Leaking kitchen tap", "Kitchen tap leaks at the base",
				"[\"plumbing\"]");
		send(patch("/api/listings/" + requestId), "{\"title\":\"Leaking sink tap\"}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.title").value("Leaking sink tap"))
				.andExpect(jsonPath("$.description").value("Kitchen tap leaks at the base"))
				.andExpect(jsonPath("$.tags", contains("plumbing")))
				.andExpect(jsonPath("$.ownerId").value(customerId));
	}

	// ------------------------------------------------------------ search / lookups

	@Test
	void tagSearchIsCaseInsensitiveWholeTagAndDistinct() throws Exception {
		long customerId = samPatel();
		createRequest(customerId, "Leaking kitchen tap", "d", "[\"plumbing\",\"Plumbing\",\"kitchen\"]");
		createRequest(customerId, "Boiler check", "d", "[\"heating\"]");

		mvc.perform(get("/api/listings/search").param("tag", "PLUMBING"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].tags", hasSize(2))); // "plumbing"/"Plumbing" stored once

		// whole tag only: a prefix or substring does not match
		mvc.perform(get("/api/listings/search").param("tag", "plumb"))
				.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
		mvc.perform(get("/api/profiles/search").param("tag", "North-District"))
				.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
	}

	@Test
	void searchWithNoMatchesReturnsEmptyArray() throws Exception {
		mvc.perform(get("/api/profiles/search").param("tag", "nothing"))
				.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
		mvc.perform(get("/api/listings/search").param("tag", "nothing"))
				.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
		mvc.perform(get("/api/profiles")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
	}

	@Test
	void ownerLookupDistinguishesEmptyFromUnknown() throws Exception {
		long customerId = samPatel();
		long otherId = createProfile("Ria Shah", "ria@example.test", "d", "[]");
		createRequest(customerId, "Leaking kitchen tap", "d", "[\"plumbing\"]");
		createRequest(customerId, "Broken socket", "d", "[\"electrical\"]");

		mvc.perform(get("/api/listings/by-owner/" + customerId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].title", containsInAnyOrder("Leaking kitchen tap", "Broken socket")));
		mvc.perform(get("/api/listings/by-owner/" + otherId))
				.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
		mvc.perform(get("/api/listings/by-owner/99999")).andExpect(status().isNotFound());
	}

	// ------------------------------------------------------------ errors

	@Test
	void invalidInputIsRejectedWith400() throws Exception {
		send(post("/api/profiles"), "{\"name\":\"\",\"email\":\"sam@example.test\",\"description\":\"d\"}")
				.andExpect(status().isBadRequest());
		send(post("/api/profiles"), "{\"name\":\"Sam\",\"email\":\"not-an-email\",\"description\":\"d\"}")
				.andExpect(status().isBadRequest());
		send(post("/api/profiles"),
				"{\"name\":\"Sam\",\"email\":\"sam@example.test\",\"description\":\"d\",\"tags\":[\" \"]}")
				.andExpect(status().isBadRequest());
		send(post("/api/profiles"), "{not json").andExpect(status().isBadRequest());

		long customerId = samPatel();
		send(post("/api/listings"), "{\"title\":\"\",\"description\":\"d\",\"ownerId\":" + customerId + "}")
				.andExpect(status().isBadRequest());
		send(post("/api/listings"), "{\"title\":\"t\",\"description\":\"d\"}").andExpect(status().isBadRequest());
		send(patch("/api/profiles/" + customerId), "{\"email\":\"bad\"}").andExpect(status().isBadRequest());
		send(patch("/api/profiles/" + customerId), "{\"name\":\"   \"}").andExpect(status().isBadRequest());

		mvc.perform(get("/api/profiles/search")).andExpect(status().isBadRequest());
		mvc.perform(get("/api/listings/search").param("tag", "  ")).andExpect(status().isBadRequest());
		mvc.perform(get("/api/profiles/abc")).andExpect(status().isBadRequest());
	}

	@Test
	void missingRecordsAndOwnersReturn404() throws Exception {
		mvc.perform(get("/api/profiles/99999")).andExpect(status().isNotFound());
		mvc.perform(get("/api/listings/99999")).andExpect(status().isNotFound());
		send(put("/api/profiles/99999"), "{\"name\":\"a\",\"email\":\"a@example.test\",\"description\":\"d\",\"tags\":[]}")
				.andExpect(status().isNotFound());
		send(patch("/api/listings/99999"), "{\"title\":\"x\"}").andExpect(status().isNotFound());

		// a listing must refer to an existing profile
		send(post("/api/listings"), "{\"title\":\"t\",\"description\":\"d\",\"tags\":[],\"ownerId\":99999}")
				.andExpect(status().isNotFound());

		long customerId = samPatel();
		long requestId = createRequest(customerId, "Leaking kitchen tap", "d", "[\"plumbing\"]");
		send(patch("/api/listings/" + requestId), "{\"ownerId\":99999}").andExpect(status().isNotFound());
		send(put("/api/listings/" + requestId),
				"{\"title\":\"t\",\"description\":\"d\",\"tags\":[],\"ownerId\":99999}")
				.andExpect(status().isNotFound());
	}

	@Test
	void duplicateEmailReturns409() throws Exception {
		long customerId = samPatel();
		long otherId = createProfile("Ria Shah", "ria@example.test", "d", "[]");

		// create, ignoring case
		send(post("/api/profiles"), "{\"name\":\"Copy\",\"email\":\"SAM@Example.Test\",\"description\":\"d\"}")
				.andExpect(status().isConflict());
		// replace and patch onto another profile's email
		send(put("/api/profiles/" + otherId),
				"{\"name\":\"Ria\",\"email\":\"sam@example.test\",\"description\":\"d\",\"tags\":[]}")
				.andExpect(status().isConflict());
		send(patch("/api/profiles/" + otherId), "{\"email\":\"sam@example.test\"}")
				.andExpect(status().isConflict());

		// keeping your own email is not a conflict
		send(put("/api/profiles/" + customerId),
				"{\"name\":\"Sam P\",\"email\":\"sam@example.test\",\"description\":\"d\",\"tags\":[]}")
				.andExpect(status().isOk());
		send(patch("/api/profiles/" + customerId), "{\"email\":\"sam@example.test\"}")
				.andExpect(status().isOk());

		mvc.perform(get("/api/profiles")).andExpect(jsonPath("$", hasSize(2)));
	}
}
