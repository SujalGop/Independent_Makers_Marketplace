# Independent Makers Marketplace

Spring Boot Lab 03 project extending Lab 02 with full Jakarta Bean Validation, database-backed pagination, custom exception classes, and centralized error handling (`GlobalExceptionHandler` + `ErrorResponse`).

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
$env:DB_PASSWORD = "your_postgres_password"
mvn spring-boot:run
```
*(If port `8080` is occupied on Windows, e.g. by EnterpriseDB `PEMHTTPD-x64`, run on port `8081`:)*
```powershell
mvn spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081"
```

### Build & Test
```bash
# Run unit and MockMvc integration tests (isolated in-memory H2 database)
mvn test
```

---

## API Reference

### Seller Profiles (`/api/profiles`)

| HTTP | Path | Method | Validation | Response |
| --- | --- | --- | --- | --- |
| `POST` | `/api/profiles` | `create` | `SellerProfileCreateRequest` | `201` `SellerProfileResponse` |
| `GET` | `/api/profiles` | `findAll` | `page` (`>=0`, default `0`), `size` (`1..100`, default `10`) | `200` `SellerProfilePageResponse` |
| `GET` | `/api/profiles/{id}` | `findById` | Positive `id` | `200` `SellerProfileResponse` |
| `PUT` | `/api/profiles/{id}` | `replace` | Positive `id` + `SellerProfileReplaceRequest` | `200` `SellerProfileResponse` |
| `PATCH` | `/api/profiles/{id}` | `patch` | Positive `id` + `SellerProfilePatchRequest` | `200` `SellerProfileResponse` |
| `GET` | `/api/profiles/search` | `searchByTag` | `tag` (nonblank, 1..40 trimmed), `page`, `size` | `200` `SellerProfilePageResponse` |

### Product Listings (`/api/listings`)

| HTTP | Path | Method | Validation | Response |
| --- | --- | --- | --- | --- |
| `POST` | `/api/listings` | `create` | `ProductCreateRequest` | `201` `ProductResponse` |
| `GET` | `/api/listings` | `findAll` | `page` (`>=0`, default `0`), `size` (`1..100`, default `10`) | `200` `ProductPageResponse` |
| `GET` | `/api/listings/{id}` | `findById` | Positive `id` | `200` `ProductResponse` |
| `PUT` | `/api/listings/{id}` | `replace` | Positive `id` + `ProductReplaceRequest` | `200` `ProductResponse` |
| `PATCH` | `/api/listings/{id}` | `patch` | Positive `id` + `ProductPatchRequest` | `200` `ProductResponse` |
| `GET` | `/api/listings/search` | `searchByTag` | `tag` (nonblank, 1..40 trimmed), `page`, `size` | `200` `ProductPageResponse` |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | Positive `ownerId`, `page`, `size` | `200` `ProductPageResponse` |

---

## Validation & PATCH Rules

| Field | Rule |
| --- | --- |
| `shopName` / `name` | Required, nonblank, `2..100` characters after trimming |
| `email` | Required, valid email format, at most `254` characters |
| `description` | Required, nonblank, `5..1000` characters after trimming |
| `categories` / `tags` | Array required, `0..10` items, each nonblank and `1..40` characters after trimming |
| `ownerId` | Required on product create/replace, positive integer |
| Search `tag` | Required, nonblank, `1..40` characters after trimming |
| `page` / `size` | `page >= 0` (default `0`), `1 <= size <= 100` (default `10`) |

- **Omitted fields in `PATCH`** preserve their existing values.
- **Explicit `null` in `PATCH`** is rejected with HTTP `400` and a field error before any data is modified.
- **Empty list `[]` in `PATCH`** clears existing `categories` or `tags`.
- **Empty object `{}` in `PATCH`** is a valid no-op (`200 OK`).

---

## Pagination Format

All 5 collection endpoints sort consistently by generated `id` ascending and paginate in the database (with explicit `COUNT(DISTINCT ...)` queries for tag searches):

```json
{
  "content": [],
  "page": 0,
  "size": 10,
  "totalElements": 0,
  "totalPages": 0,
  "first": true,
  "last": true
}
```

- No matches → `content: []`, `totalElements: 0`, `totalPages: 0`, `first: true`, `last: true`.
- Out-of-range page with matches → `content: []` with accurate `totalElements` and `totalPages`.

---

## Centralized Error Handling

`GlobalExceptionHandler` (`@RestControllerAdvice`) returns `ErrorResponse` JSON for all errors:

```json
{
  "status": 400,
  "message": "Validation failed",
  "path": "/api/profiles",
  "errors": {
    "shopName": "Shop name must be between 2 and 100 characters after trimming"
  }
}
```

| Exception / Error | HTTP | Handler Method |
| --- | --- | --- |
| `SellerProfileNotFoundException` | `404` | `handleSellerProfileNotFound` |
| `ProductNotFoundException` | `404` | `handleProductNotFound` |
| `DuplicateSellerProfileEmailException` | `409` | `handleDuplicateSellerProfileEmail` |
| `InvalidRequestException` | `400` | `handleInvalidRequest` |
| `MethodArgumentNotValidException` | `400` | `handleBodyValidation` |
| `ConstraintViolationException` / `HandlerMethodValidationException` | `400` | `handleParameterValidation` |
| Unreadable JSON, wrong param type, missing required param | `400` | `handleMalformedRequest` |
| Framework HTTP errors (`405`, `415`, `406`, `404`) | preserved | specific handlers |
| Unexpected `Exception` | `500` | `catchAll` (safe `"Internal server error"`, empty `errors`, logged server-side) |

---

## Verification Checklist

| # | Request / Scenario | Expected |
| --- | --- | --- |
| 1 | `POST /api/profiles` (`Clay Studio`, `clay@example.test`, `["ceramics"]`) | `201 Created` |
| 2 | `POST /api/listings` (`Glazed tea mug`, `["drinkware"]`, `ownerId: 1`) | `201 Created` |
| 3 | All 5 paginated routes (`page`, `size`, sorted by `id` ASC) | `200 OK` with page metadata |
| 4 | Mixed-case tag search (`CERAMICS`, `DrInKwArE`) and unmatched tag | `200 OK` distinct count / empty page (`first=true, last=true, totalPages=0`) |
| 5 | Out-of-range page with matches | `200 OK`, `content: []`, accurate totals |
| 6 | Invalid `POST`, `PUT`, `PATCH` (trimmed lengths, email, >10 tags, blank tag) | `400 Bad Request` with `errors` map |
| 7 | `PATCH` empty `{}` / `[]` tags / explicit `null` | `200` no-op / `200` cleared / `400` rejected (data unchanged) |
| 8 | Invalid ID (`0`, `-5`, `abc`), paging (`page=-1`, `size=101`), blank/missing `tag` | `400 Bad Request` |
| 9 | Missing profile/listing, unknown `ownerId` | `404 Not Found` |
| 10 | Duplicate email (case-insensitive) | `409 Conflict` |
| 11 | Malformed JSON, `DELETE` (`405`), `text/plain` (`415`) | `400` / `405` / `415` |
| 12 | Simulated unexpected exception | `500` with `"Internal server error"` and `{}` |
