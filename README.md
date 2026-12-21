# Independent Makers Marketplace

Spring Boot Lab 02 project providing a persisted directory of seller profiles (`SellerProfile`) and their product listings (`Product`) with DTO-based REST APIs.

- **Application name:** `Independent Makers Marketplace`
- **Base package:** `edu.sst.independentmakersmarketplace`
- **Entry point:** `edu.sst.independentmakersmarketplace.IndependentMakersMarketplaceApplication`
- **Stack:** Java 17+, Spring Boot 3.4.4, Spring Web, Spring Data JPA, Jakarta Bean Validation, PostgreSQL (runtime), H2 (test scope)

---

## Setup & Running Locally

### Prerequisites
- JDK 17 or newer
- Maven 3.8+
- PostgreSQL running locally on port `5432`

### Create the PostgreSQL Database
```sql
CREATE DATABASE independent_makers_marketplace;
```

### Configure Environment Variables
`src/main/resources/application.properties` reads database settings from environment variables so credentials are never committed to Git:

| Environment variable | Default |
| --- | --- |
| `DB_URL` | `jdbc:postgresql://localhost:5432/independent_makers_marketplace` |
| `DB_USERNAME` | `postgres` |
| `DB_PASSWORD` | *(empty — set this to your PostgreSQL password)* |

**PowerShell:**
```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5432/independent_makers_marketplace"
$env:DB_USERNAME = "postgres"
$env:DB_PASSWORD = "your_password"
mvn spring-boot:run
```

### Build, Test, and Run
```bash
# Run integration tests (uses an isolated in-memory H2 database)
mvn test

# Start the application on http://localhost:8080 (connects to PostgreSQL)
mvn spring-boot:run
```

### Database Schema
With `spring.jpa.hibernate.ddl-auto=update`, Hibernate automatically creates and preserves these tables in PostgreSQL across restarts:
- `seller_profiles` (`id`, `shop_name`, `email` UNIQUE, `description`)
- `seller_profile_categories` (`seller_profile_id` FK, `category`)
- `products` (`id`, `name`, `description`, `owner_id` FK → `seller_profiles.id`)
- `product_tags` (`product_id` FK, `tag`)

---

## API Reference

### Seller Profiles (`/api/profiles`)

| HTTP | Path | Controller / Service Method | Success Status |
| --- | --- | --- | --- |
| `POST` | `/api/profiles` | `create` | `201 Created` |
| `GET` | `/api/profiles` | `findAll` | `200 OK` |
| `GET` | `/api/profiles/{id}` | `findById` | `200 OK` |
| `PUT` | `/api/profiles/{id}` | `replace` | `200 OK` |
| `PATCH` | `/api/profiles/{id}` | `patch` | `200 OK` |
| `GET` | `/api/profiles/search?tag=...` | `searchByTag` | `200 OK` |

### Product Listings (`/api/listings`)

| HTTP | Path | Controller / Service Method | Success Status |
| --- | --- | --- | --- |
| `POST` | `/api/listings` | `create` | `201 Created` |
| `GET` | `/api/listings` | `findAll` | `200 OK` |
| `GET` | `/api/listings/{id}` | `findById` | `200 OK` |
| `PUT` | `/api/listings/{id}` | `replace` | `200 OK` |
| `PATCH` | `/api/listings/{id}` | `patch` | `200 OK` |
| `GET` | `/api/listings/search?tag=...` | `searchByTag` | `200 OK` |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | `200 OK` |

### Error Status Codes
No global error handler is included (per Lab 02 scope). Services raise `ResponseStatusException` and controllers use `@Valid`, relying on Spring Boot's default error responses (`server.error.include-message=always`):
- `400 Bad Request` — Invalid input (blank required field, malformed email, blank/null tag entry, missing/blank `tag` query parameter, non-positive `ownerId`).
- `404 Not Found` — Missing seller profile, missing product listing, or unknown `ownerId` on create/replace/patch/by-owner lookup.
- `409 Conflict` — Contact email already belongs to another seller profile (checked case-insensitively via `findByEmailIgnoreCase` and backed by a unique database constraint).

---

## Sample Walkthrough (`curl`)

### 1. Create `Clay Studio`
```bash
curl -X POST http://localhost:8080/api/profiles \
  -H "Content-Type: application/json" \
  -d '{
    "shopName": "Clay Studio",
    "email": "clay@example.test",
    "description": "Makes ceramic kitchenware",
    "categories": ["ceramics"]
  }'
```

### 2. Create `Glazed tea mug` under that profile (`ownerId: 1`)
```bash
curl -X POST http://localhost:8080/api/listings \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Glazed tea mug",
    "description": "Handmade blue stoneware mug",
    "tags": ["drinkware"],
    "ownerId": 1
  }'
```

### 3. Search by tag (case-insensitive, exact tag match, distinct results)
```bash
curl "http://localhost:8080/api/profiles/search?tag=CERAMICS"
curl "http://localhost:8080/api/listings/search?tag=DrInKwArE"
```

### 4. Retrieve listings by owner
```bash
curl http://localhost:8080/api/listings/by-owner/1
```

---

## DTO Design & Update Semantics

Entities remain strictly in the persistence and service layers. Controllers accept request DTOs for writes and return response DTOs for reads and writes:

| Resource | Create DTO | Replace DTO | Patch DTO | Response DTO |
| --- | --- | --- | --- | --- |
| `SellerProfile` | `SellerProfileCreateRequest` | `SellerProfileReplaceRequest` | `SellerProfilePatchRequest` | `SellerProfileResponse` |
| `Product` | `ProductCreateRequest` | `ProductReplaceRequest` | `ProductPatchRequest` | `ProductResponse` |

### `PUT` vs. `PATCH` and Explicit `null` Handling
- **`PUT` (full replace):** Requires the full editable state (`shopName`/`email` for profiles, `name`/`ownerId` for products). Optional fields (`description`, `categories`/`tags`) are replaced with whatever is supplied (`null` clears `description` or sets tags to `[]`). Generated `id` is always preserved.
- **`PATCH` (partial update):** Updates only non-null fields. **Both omitted fields and explicit `null` JSON values are treated as no-ops and preserve the existing stored value.** Supplied non-null fields are validated (e.g., blank `shopName`, invalid `email`, blank tag elements, or non-positive `ownerId` return `400 Bad Request`). Generated `id` is always preserved.
- **Email uniqueness on update:** Updating a profile with its own email (even with different casing) succeeds with `200 OK`; using another profile's email returns `409 Conflict`.
- **Tag normalization:** Categories and tags are trimmed, rejected with `400` if any entry is `null`/blank, and deduplicated case-insensitively while preserving the first-seen casing.

---

## Verification Checklist

Run these requests against `http://localhost:8080` (or `http://localhost:8081` if port `8080` is occupied):

| # | Request | Expected Status & Check |
| --- | --- | --- |
| 1 | `POST /api/profiles` (`Clay Studio`, `clay@example.test`, `["ceramics"]`) | `201 Created`, returns generated `id` |
| 2 | `GET /api/profiles` & `GET /api/profiles/{id}` | `200 OK`, returns DTO fields only |
| 3 | `POST /api/listings` (`Glazed tea mug`, `["drinkware"]`, `ownerId: 1`) | `201 Created`, returns `ownerId` |
| 4 | `GET /api/listings` & `GET /api/listings/{id}` | `200 OK`, returns DTO fields (`ownerId`, no entity object) |
| 5 | `GET /api/profiles/search?tag=CERAMICS` / `?tag=ceramic` | `200 OK`, 1 distinct match / `[]` |
| 6 | `GET /api/listings/search?tag=DrInKwArE` / `?tag=woodwork` | `200 OK`, 1 distinct match / `[]` |
| 7 | `GET /api/listings/by-owner/{ownerId}` (existing / unknown) | `200 OK` (list or `[]`) / `404 Not Found` |
| 8 | `PUT /api/profiles/{id}` (full editable state) | `200 OK`, preserves `id` |
| 9 | `PATCH /api/profiles/{id}` (`{"shopName": null, "description": "..."}`) | `200 OK`, preserves `shopName`, updates `description` |
| 10 | `PATCH /api/listings/{id}` (`{"name": null, "tags": [...]}`) | `200 OK`, preserves `name`, updates `tags` |
| 11 | `POST /api/profiles` with duplicate email (`CLAY@EXAMPLE.TEST`) | `409 Conflict` |
| 12 | Invalid payload, blank `tag`, or negative `ownerId` | `400 Bad Request` |
| 13 | Missing profile or listing ID | `404 Not Found` |
| 14 | Stop & restart server, then `GET /api/profiles` & `GET /api/listings` | Records persist in PostgreSQL |

- [x] Create, list, retrieve, replace (`PUT`), and patch (`PATCH`) for `/api/profiles` and `/api/listings`
- [x] Confirm responses contain DTO fields (`ownerId` on products, no raw entity objects)
- [ ] Confirm records persist in PostgreSQL after stopping and restarting `mvn spring-boot:run`
- [x] Confirm `PATCH` with explicit `null` preserves existing fields while updating supplied fields
- [x] Confirm mixed-case exact tag search (`CERAMICS`, `DrInKwArE`) returns distinct matches and partial/unmatched tags return `[]`
- [x] Confirm error responses: `400` invalid input, `404` missing record / unknown owner, `409` duplicate email (case-insensitive)
- [x] Confirm `/api/listings/by-owner/{ownerId}` returns `[]` for an existing seller with no listings and `404` for an unknown seller

### Verification Summary
- **`mvn test`:** `Tests run: 5, Failures: 0, Errors: 0, Skipped: 0` (`BUILD SUCCESS`, isolated in-memory H2 database).
- **Live PostgreSQL API verification (`http://localhost:8081`):**
  - `POST /api/profiles` (`Clay Studio`) → `201 Created` (`id=1`)
  - `POST /api/listings` (`Glazed tea mug`, `ownerId=1`) → `201 Created` (`id=1`)
  - `GET /api/profiles/search?tag=CERAMICS` → `200 OK` (1 match); `?tag=ceramic` → `200 OK` (`[]`)
  - `GET /api/listings/search?tag=DrInKwArE` → `200 OK` (1 match); `?tag=woodwork` → `200 OK` (`[]`)
  - `GET /api/listings/by-owner/1` → `200 OK` (1 match); `/by-owner/99999` → `404 Not Found`
  - `PUT /api/profiles/1` → `200 OK` (full replace, preserves `id=1`)
  - `PATCH /api/profiles/1` (`shopName: null`) → `200 OK` (preserves `shopName`, updates `description`)
  - `PATCH /api/listings/1` (`name: null`) → `200 OK` (preserves `name`, updates `tags`)
  - Duplicate email (`CLAY@EXAMPLE.TEST`) → `409 Conflict`
  - Invalid input & blank `tag` → `400 Bad Request`
  - Missing profile / missing listing / unknown owner → `404 Not Found`
- **Restart check remaining:** Stop and restart the running server, then verify `GET /api/profiles` and `GET /api/listings` still return `Clay Studio` and `Glazed tea mug`.
