# Home Repair Service Hub — Spring Boot Lab 02

Customer profiles and the basic repair requests they post, exposed as a DTO-based REST API.
Base package `edu.sst.homerepairservicehub`, entry point `HomeRepairServiceHubApplication`.

Stack: Spring Boot 4.1.2, Java 17+, Spring Web MVC, Spring Data JPA (Hibernate), Bean Validation, PostgreSQL (default) or file-based H2.

> Lab scope: two persisted modules and their APIs. Provider accounts, quotes, booking, private addresses and job
> tracking are later labs. Authentication, pagination and a global error handler are out of scope. All demo data is fictional.

## 1. Modules

| Module | Entity (`entity`) | Controller (`/api/...`) | Service | Repository |
|---|---|---|---|---|
| Customers | `CustomerProfile` | `CustomerProfileController` `/api/profiles` | `CustomerProfileService` | `CustomerProfileRepository` |
| Repair requests | `RepairRequest` | `RepairRequestController` `/api/listings` | `RepairRequestService` | `RepairRequestRepository` |

```
src/main/java/edu/sst/homerepairservicehub
├── HomeRepairServiceHubApplication.java
├── controller/   CustomerProfileController, RepairRequestController
├── service/      CustomerProfileService, RepairRequestService (+ package-private TagUtils)
├── repository/   CustomerProfileRepository, RepairRequestRepository
├── entity/       CustomerProfile, RepairRequest
└── dto/          <Entity>CreateRequest / ReplaceRequest / PatchRequest / Response
```

### Data model

**CustomerProfile** (`customer_profile`): `id` (generated), `name`, `email` (unique), `description` (general service area), `tags` (area tags, table `customer_profile_tags`).

**RepairRequest** (`repair_request`): `id` (generated), `title`, `description` (problem description), `tags` (repair categories, table `repair_request_tags`), `owner` → `@ManyToOne` `CustomerProfile` (column `customer_id`, not null).
One profile can own many requests; a request must refer to an existing profile. The relationship is persisted through JPA as a foreign key.

## 2. Setup and run

Requires JDK 17 or newer. Maven is not needed: use the wrapper (`./mvnw`, or `mvnw.cmd` on Windows).

### Option A — PostgreSQL (default)

```sql
-- in psql as a superuser
CREATE USER homerepair WITH PASSWORD 'homerepair';
CREATE DATABASE homerepairhub OWNER homerepair;
```

or `docker compose up -d` (uses `docker-compose.yml`, same names and credentials).

```bash
./mvnw spring-boot:run
```

Defaults can be overridden with environment variables: `DB_URL` (default `jdbc:postgresql://localhost:5432/homerepairhub`), `DB_USERNAME`, `DB_PASSWORD`.
Tables are created and updated automatically (`spring.jpa.hibernate.ddl-auto=update`), and rows survive restarts.

### Option B — no database install (file-based H2)

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=h2
```

Data is stored in `./data/homerepairhub.mv.db` (git-ignored) and also survives restarts.

The API listens on `http://localhost:8080`.

### Tests

```bash
./mvnw test
```

`HomeRepairServiceHubApiTests` runs both modules end to end (controller → service → JPA) against an in-memory H2 database.

## 3. Endpoints

| Method | Path | Java method | Success |
|---|---|---|---|
| POST | `/api/profiles` | `create` | 201 |
| GET | `/api/profiles` | `findAll` | 200 |
| GET | `/api/profiles/{id}` | `findById` | 200 |
| PUT | `/api/profiles/{id}` | `replace` | 200 |
| PATCH | `/api/profiles/{id}` | `patch` | 200 |
| GET | `/api/profiles/search?tag=` | `searchByTag` | 200 |
| POST | `/api/listings` | `create` | 201 |
| GET | `/api/listings` | `findAll` | 200 |
| GET | `/api/listings/{id}` | `findById` | 200 |
| PUT | `/api/listings/{id}` | `replace` | 200 |
| PATCH | `/api/listings/{id}` | `patch` | 200 |
| GET | `/api/listings/search?tag=` | `searchByTag` | 200 |
| GET | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | 200 |

Status codes: **201** create, **200** reads/updates, **400** invalid input, **404** missing record or owner, **409** conflicting contact email.
A list or search with no matches returns `[]`.

### Examples (the lab sample)

```bash
# Create the customer
curl -s -X POST localhost:8080/api/profiles -H 'Content-Type: application/json' -d '{
  "name": "Sam Patel", "email": "sam@example.test",
  "description": "Customer in North District", "tags": ["north-district"] }'
# -> 201 {"id":1,"name":"Sam Patel","email":"sam@example.test","description":"Customer in North District","tags":["north-district"]}

# Create the repair request under that profile
curl -s -X POST localhost:8080/api/listings -H 'Content-Type: application/json' -d '{
  "title": "Leaking kitchen tap", "description": "Kitchen tap leaks at the base",
  "tags": ["plumbing"], "ownerId": 1 }'
# -> 201 {"id":1,"title":"Leaking kitchen tap","description":"Kitchen tap leaks at the base","tags":["plumbing"],"ownerId":1}

# Find each record by tag (case-insensitive, whole tag)
curl -s 'localhost:8080/api/profiles/search?tag=North-District'
curl -s 'localhost:8080/api/listings/search?tag=PLUMBING'

# Retrieve the listing through its owner
curl -s localhost:8080/api/listings/by-owner/1

# PUT replaces the full editable state
curl -s -X PUT localhost:8080/api/listings/1 -H 'Content-Type: application/json' -d '{
  "title": "Leaking kitchen tap", "description": "Leak is worse now", "tags": ["plumbing","kitchen"], "ownerId": 1 }'

# PATCH changes only what is supplied
curl -s -X PATCH localhost:8080/api/profiles/1 -H 'Content-Type: application/json' -d '{"description":"Customer in North and East District"}'
```

A Postman collection with tests is in [`postman/HomeRepairServiceHub-Lab02.postman_collection.json`](postman/HomeRepairServiceHub-Lab02.postman_collection.json)
(import it, start the app on a fresh database, run the folders in order; it also serves as the request checklist below).

## 4. DTO decisions

Each resource has four DTOs (records) in `edu.sst.homerepairservicehub.dto`. Entities never leave the service layer.

| DTO | Fields | Rules |
|---|---|---|
| `CustomerProfileCreateRequest` | name, email, description, tags | name/email/description required; valid email; `tags` optional (defaults to none) |
| `CustomerProfileReplaceRequest` | name, email, description, tags | all four required (PUT = full editable state) |
| `CustomerProfilePatchRequest` | name, email, description, tags | all optional; supplied values are validated |
| `CustomerProfileResponse` | id, name, email, description, tags | |
| `RepairRequestCreateRequest` | title, description, tags, ownerId | title/description/ownerId required; `tags` optional |
| `RepairRequestReplaceRequest` | title, description, tags, ownerId | all four required |
| `RepairRequestPatchRequest` | title, description, tags, ownerId | all optional |
| `RepairRequestResponse` | id, title, description, tags, **ownerId** | the owner is exposed as an id, not a nested entity |

- **IDs** are generated by the database and are not accepted in request bodies, so PUT/PATCH always preserve them.
- **Tags** are trimmed, de-duplicated ignoring case (first spelling wins), and returned in case-insensitive alphabetical order. At most 20 tags of up to 50 characters each.
- **Emails** are trimmed; uniqueness is checked ignoring case (`findByEmailIgnoreCase`), with the unique column as the final guard against races. A profile may keep its own email on PUT/PATCH.
- **Moving a request** to another customer is allowed through `ownerId` on PUT/PATCH; the new owner must exist (404 otherwise).
- Services map DTOs ⇄ entities, check that the owner exists, and apply the update rules. Controllers only bind input and delegate.

### How PATCH handles `null`

PATCH changes only the fields that are **supplied with a value**. A field that is **absent** or **explicitly `null`** is treated as "not supplied" and the stored value is kept.
So `{"name": null}` changes nothing (it does not erase the name). A supplied string must not be blank (400). To clear tags send an empty array: `{"tags": []}`.

## 5. Repositories

- `CustomerProfileRepository`: `findByEmailIgnoreCase`, `findDistinctByTag`
- `RepairRequestRepository`: `findDistinctByTag`, `findByOwner_Id`

Both extend `JpaRepository<Entity, Long>` and reuse inherited `save`, `findById` and `findAll`.
`findDistinctByTag` is a custom JPQL query with a bound parameter (`lower(t) = lower(:tag)`), so it matches a complete tag regardless of case and returns each record once.
`findByOwner_Id` is derived from the `owner.id` property path; `RepairRequestService.findByOwnerId` first checks that the profile exists (404), so an existing owner with no requests returns `[]`.

## 6. Verification results

### Automated: `./mvnw test` → 10 tests, 0 failures

| Check | Covered by |
|---|---|
| Sample walkthrough: create, find each by tag, retrieve listing via owner | `sampleWalkthrough` |
| GET responses contain DTO fields (no entity/`owner` object) | `responsesContainDtoFieldsOnly` |
| PUT replaces full state, keeps IDs, rejects missing required field (400) | `putReplacesTheFullEditableState` |
| PATCH one field preserves the rest; explicit `null` leaves values unchanged; `[]` clears tags | `patchChangesOnlySuppliedFieldsAndTreatsNullAsUnchanged` |
| Mixed-case tag search, whole tag only, duplicates returned once | `tagSearchIsCaseInsensitiveWholeTagAndDistinct` |
| No results → `[]` | `searchWithNoMatchesReturnsEmptyArray` |
| Existing owner with no listings → `[]`; unknown owner → 404 | `ownerLookupDistinguishesEmptyFromUnknown` |
| Invalid input → 400 (blank, bad email, blank tag, malformed JSON, missing/blank `tag`, non-numeric id) | `invalidInputIsRejectedWith400` |
| Missing record or owner → 404 | `missingRecordsAndOwnersReturn404` |
| Duplicate email → 409 (create, PUT, PATCH, ignoring case; own email allowed) | `duplicateEmailReturns409` |

### Manual: restart persistence

Packaged jar run with the file-based H2 profile: created Sam Patel and "Leaking kitchen tap", stopped the application, started it again, and the profile, the listing,
`GET /api/listings/by-owner/1` and `GET /api/listings/search?tag=PLUMBING` all returned the same records. A duplicate email (`SAM@example.test`) returned 409 and an unknown owner returned 404.
The same persistence applies to PostgreSQL (`ddl-auto=update` never drops data).

### Request checklist (also in the Postman collection)

- [ ] POST profile → 201; POST listing → 201; GET lists and by id → 200
- [ ] `search?tag=North-District` and `search?tag=PLUMBING` → one match each
- [ ] `by-owner/{id}` → the listing; unknown owner → 404; owner with none → `[]`
- [ ] PUT profile/listing → 200, IDs unchanged
- [ ] PATCH description only → other fields unchanged; PATCH `{"name":null}` → unchanged
- [ ] Invalid body / blank tag → 400; missing id/owner → 404; duplicate email → 409
- [ ] Restart the app → data still present

## 7. Submission checklist

1. Push this project to GitHub and confirm the instructor can access the repository.
2. In the Lab 02 submission form enter your full name, SST email, and SST roll number exactly as in your SST records.
3. Provide the repository URL and the **full 40-character commit hash** to grade (`git rev-parse HEAD`), and verify that commit is pushed.
