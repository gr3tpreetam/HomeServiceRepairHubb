# Home Repair Service Hub (Lab 02)

Spring Boot 4.1.2 / Java 25 REST API for managing `CustomerProfile` and `RepairRequest` records backed by PostgreSQL and Spring Data JPA.

## Setup & Database Configuration

### 1. Prerequisites
- Java 25
- PostgreSQL running locally on port `5432`
- Spring Boot `4.1.2` (managed via the included Maven Wrapper; no separate Maven install required)

### 2. Clone the Repository
```bash
git clone https://github.com/gr3tpreetam/HomeServiceRepairHubb.git
cd HomeServiceRepairHubb
```

Run all commands below from the **project root directory**, because `.env` and `src/main/resources/application-local.properties` are loaded relative to it via `spring.config.import` in `src/main/resources/application.properties`.

### 3. Create the Database
Create an empty PostgreSQL database (for example, `homerepairhub`):

```sql
CREATE DATABASE homerepairhub;
```

### 4. Configure Database Credentials & Run (Kept Out of Git)
`src/main/resources/application.properties` loads `optional:file:.env[.properties]` and `optional:classpath:application-local.properties` (both ignored by `.gitignore`), and defaults `server.port` to `8080`. The running app is served at `http://localhost:8080`.

**Option A — Environment variables (or a root `.env` file):**

```properties
DB_NAME=homerepairhub
DB_USERNAME=postgres
DB_PASSWORD=<your-local-password>
```

PowerShell:
```powershell
$env:DB_NAME="homerepairhub"
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="<your-local-password>"
.\mvnw.cmd spring-boot:run
```

Bash / Zsh:
```bash
export DB_NAME=homerepairhub
export DB_USERNAME=postgres
export DB_PASSWORD=<your-local-password>
./mvnw spring-boot:run
```

**Option B — Local properties file (`src/main/resources/application-local.properties`, gitignored):**

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/homerepairhub
spring.datasource.username=postgres
spring.datasource.password=<your-local-password>
```

Then start the app from the project root with `.\mvnw.cmd spring-boot:run` (PowerShell) or `./mvnw spring-boot:run` (Bash/Zsh).

Hibernate uses `spring.jpa.hibernate.ddl-auto=update`, so tables are created automatically and data persists across application restarts.

## DTO & Design Decisions

1. **Tag storage (`@ElementCollection`)**:
   - `CustomerProfile.areaTags` and `RepairRequest.categoryTags` are stored as `Set<String>` with `@ElementCollection` join tables rather than comma-separated strings.
   - This guarantees exact, case-insensitive tag matching (`LOWER(t) = LOWER(:tag)` with `DISTINCT`) so searching for `north` does **not** match `north-district`.
2. **Explicit `null` handling in `PATCH`**:
   - Both `CustomerProfilePatchRequest` and `RepairRequestPatchRequest` treat `null` fields (whether omitted or explicitly sent as `null` in JSON) as **no change**.
   - Non-null string fields are validated so blank strings (e.g. `""` or `"   "`) or malformed emails are rejected with `400 Bad Request`.
3. **Changing `ownerId` in `RepairRequest` `PUT` / `PATCH`**:
   - `RepairRequestReplaceRequest` requires `ownerId` as part of the full resource state and allows reassigning a repair request to another existing `CustomerProfile`.
   - `RepairRequestPatchRequest` also allows updating `ownerId` when a non-null `ownerId` is supplied.
   - In both cases, if the target `ownerId` does not exist, the API returns `404 Not Found`.
4. **Transaction-scoped DTO mapping & `spring.jpa.open-in-view=false`**:
   - `spring.jpa.open-in-view=false` closes the Hibernate session as soon as each `@Transactional` service method returns.
   - Because `@ElementCollection` tags and `@ManyToOne(fetch = FetchType.LAZY) owner` load lazily, entities are mapped to `*Response` DTOs inside `@Transactional` service methods and entities are never returned from controllers.
5. **`TagNormalizer` behavior**:
   - `TagNormalizer` trims whitespace around each tag, drops `null` and blank/empty entries, deduplicates exact matches via `LinkedHashSet`, and **preserves original case** (so both `Plumbing` and `plumbing` can be stored).
   - Case-insensitive matching happens at query time via `LOWER(t) = LOWER(:tag)` in `findDistinctByTag`.
6. **Empty tag lists (`[]`)**:
   - On `Create` and `Replace`, `areaTags` and `categoryTags` only require `@NotNull` on the set (and `@NotBlank` on each tag element), so an empty list `[]` is allowed while omitting the field or passing `null` returns `400 Bad Request`.
   - On `PATCH`, sending `[]` is non-null, so it **clears** the existing tags; omitting the field or sending `null` leaves existing tags unchanged.
7. **Email normalization & uniqueness**:
   - `CustomerProfileService` trims `email` on `create`, `replace`, and `patch`, and calls `findByEmailIgnoreCase` to reject duplicates with `409 Conflict`.
   - On `replace` and `patch`, the check skips the record whose `id` matches the profile being updated so sending back its own email (even in different casing) does not return `409`.
   - The `CustomerProfile.email` column also has a JPA `@Column(nullable = false, unique = true)` constraint, which acts as a case-sensitive database backstop.
8. **Tag search behavior (`GET /api/profiles/search`, `GET /api/listings/search`)**:
   - `tag` is a required `@RequestParam`; omitting `?tag=...` returns `400 Bad Request`.
   - A blank `tag` (e.g. `?tag=` or `?tag=%20`) returns `200 OK` with `[]` without querying the database.
   - A search with no matching records returns `200 OK` with `[]`.
9. **By-owner lookup (`GET /api/listings/by-owner/{ownerId}`)**:
   - `RepairRequestService.findByOwnerId` verifies `customerProfileRepository.existsById(ownerId)` first and throws `404 Not Found` if the owner does not exist.
   - An existing owner with no repair requests returns `200 OK` with `[]`.

## DTO Overview

All eight DTOs live in `edu.sst.homerepairservicehub.dto`:

| DTO | Fields & Validation |
|---|---|
| `CustomerProfileCreateRequest` | `name` (`@NotBlank`, required), `email` (`@NotBlank @Email`, required), `description` (`@NotBlank`, required), `areaTags` (`@NotNull` `Set<@NotBlank String>`, required; `[]` allowed) |
| `CustomerProfileReplaceRequest` | `name` (`@NotBlank`, required), `email` (`@NotBlank @Email`, required), `description` (`@NotBlank`, required), `areaTags` (`@NotNull` `Set<@NotBlank String>`, required; `[]` allowed) |
| `CustomerProfilePatchRequest` | `name` (optional, non-blank when supplied), `email` (optional, valid non-blank `@Email` when supplied), `description` (optional, non-blank when supplied), `areaTags` (optional `Set<@NotBlank String>`) |
| `CustomerProfileResponse` | `id` (`Long`), `name` (`String`), `email` (`String`), `description` (`String`), `areaTags` (`Set<String>`) |
| `RepairRequestCreateRequest` | `title` (`@NotBlank`, required), `description` (`@NotBlank`, required), `categoryTags` (`@NotNull` `Set<@NotBlank String>`, required; `[]` allowed), `ownerId` (`@NotNull Long`, required) |
| `RepairRequestReplaceRequest` | `title` (`@NotBlank`, required), `description` (`@NotBlank`, required), `categoryTags` (`@NotNull` `Set<@NotBlank String>`, required; `[]` allowed), `ownerId` (`@NotNull Long`, required) |
| `RepairRequestPatchRequest` | `title` (optional, non-blank when supplied), `description` (optional, non-blank when supplied), `categoryTags` (optional `Set<@NotBlank String>`), `ownerId` (optional `Long`) |
| `RepairRequestResponse` | `id` (`Long`), `title` (`String`), `description` (`String`), `categoryTags` (`Set<String>`), `ownerId` (`Long`) |

On both `PatchRequest` DTOs, every field is optional (`null` means no change), but any supplied non-null string field must match `@Pattern(regexp = ".*\\S.*")` (must not be blank) and any tag element must satisfy `@NotBlank`.

## API Endpoints & Examples

### Customer Profiles (`/api/profiles`)

- `POST /api/profiles` (`201 Created`, `400 Bad Request`, `409 Conflict`)
  ```json
  {
    "name": "Sam Patel",
    "email": "sam@example.test",
    "description": "Customer in North District",
    "areaTags": ["north-district"]
  }
  ```
- `GET /api/profiles` (`200 OK`)
- `GET /api/profiles/{id}` (`200 OK`, `404 Not Found`)
- `PUT /api/profiles/{id}` (`200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict`)
  ```json
  {
    "name": "Sam Patel",
    "email": "sam@example.test",
    "description": "Customer in North District (verified)",
    "areaTags": ["north-district", "downtown"]
  }
  ```
- `PATCH /api/profiles/{id}` (`200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict`) — single-field update leaves all other fields unchanged:
  ```json
  {
    "description": "Customer in North District - evenings preferred"
  }
  ```
  Response (`200 OK`):
  ```json
  {
    "id": 1,
    "name": "Sam Patel",
    "email": "sam@example.test",
    "description": "Customer in North District - evenings preferred",
    "areaTags": ["north-district", "downtown"]
  }
  ```
- `GET /api/profiles/search?tag=north-district` (`200 OK`, `400 Bad Request` if `tag` param is omitted)

Example `CustomerProfileResponse` (`200 OK` / `201 Created`):
```json
{
  "id": 1,
  "name": "Sam Patel",
  "email": "sam@example.test",
  "description": "Customer in North District",
  "areaTags": ["north-district"]
}
```

### Repair Requests (`/api/listings`)

- `POST /api/listings` (`201 Created`, `400 Bad Request`, `404 Not Found`)
  ```json
  {
    "title": "Leaking kitchen tap",
    "description": "Kitchen tap leaks at the base",
    "categoryTags": ["plumbing"],
    "ownerId": 1
  }
  ```
- `GET /api/listings` (`200 OK`)
- `GET /api/listings/{id}` (`200 OK`, `404 Not Found`)
- `PUT /api/listings/{id}` (`200 OK`, `400 Bad Request`, `404 Not Found`)
  ```json
  {
    "title": "Leaking kitchen tap",
    "description": "Kitchen tap leaks steadily at the base and needs seal replacement",
    "categoryTags": ["plumbing", "kitchen"],
    "ownerId": 1
  }
  ```
- `PATCH /api/listings/{id}` (`200 OK`, `400 Bad Request`, `404 Not Found`) — single-field update leaves all other fields unchanged:
  ```json
  {
    "title": "Urgent leaking kitchen tap"
  }
  ```
  Response (`200 OK`):
  ```json
  {
    "id": 1,
    "title": "Urgent leaking kitchen tap",
    "description": "Kitchen tap leaks steadily at the base and needs seal replacement",
    "categoryTags": ["plumbing", "kitchen"],
    "ownerId": 1
  }
  ```
- `GET /api/listings/search?tag=plumbing` (`200 OK`, `400 Bad Request` if `tag` param is omitted)
- `GET /api/listings/by-owner/{ownerId}` (`200 OK`, `404 Not Found`)

Example `RepairRequestResponse` (`200 OK` / `201 Created`):
```json
{
  "id": 1,
  "title": "Leaking kitchen tap",
  "description": "Kitchen tap leaks at the base",
  "categoryTags": ["plumbing"],
  "ownerId": 1
}
```

## Verification Results

### Automated Tests (`./mvnw test` / `.\mvnw.cmd test`)

Executed `.\mvnw.cmd test`: **23 tests run, 0 failures, 0 errors, 0 skipped** (`BUILD SUCCESS`):
- `CustomerProfileControllerTest` (`@WebMvcTest` with `@MockitoBean` service and `MockMvc`): 6 tests passed
- `RepairRequestControllerTest` (`@WebMvcTest` with `@MockitoBean` service and `MockMvc`): 4 tests passed
- `CustomerProfileServiceTest` (Mockito unit tests): 7 tests passed
- `RepairRequestServiceTest` (Mockito unit tests): 6 tests passed

### Verification Table

| Check | Expected Result | Actual Result |
|---|---|---|
| `CustomerProfileServiceTest` (Mockito unit tests) | All service rules pass (unique email, 404/409, PATCH partial update, blank tag search) | Passed (7/7 via `.\mvnw.cmd test`) |
| `RepairRequestServiceTest` (Mockito unit tests) | All service rules pass (owner check, 404s, empty list for existing owner, PUT owner change, PATCH) | Passed (6/6 via `.\mvnw.cmd test`) |
| `CustomerProfileControllerTest` (`@WebMvcTest` + `MockMvc`) | 201 create, 400 invalid/missing body, 409 conflict, 404 missing, 200 PUT/PATCH/search | Passed (6/6 via `.\mvnw.cmd test`) |
| `RepairRequestControllerTest` (`@WebMvcTest` + `MockMvc`) | 201 create, 400 invalid, 404 missing owner, 200 by-owner/PUT/PATCH/search | Passed (4/4 via `.\mvnw.cmd test`) |
| Live PostgreSQL startup (`spring-boot:run`) & restart persistence | App boots, creates tables via `ddl-auto=update`, and retains records across restarts | Not yet run |
| Postman: `CustomerProfile` CRUD & search (`Sam Patel`, `sam@example.test`) | 201 create, 200 list/get/replace/patch/search | Not yet run |
| Postman: `RepairRequest` CRUD, search & by-owner (`Leaking kitchen tap`) | 201 create, 200 list/get/replace/patch/search/by-owner | Not yet run |
| Postman: Case-insensitive & non-partial tag search (`PLUMBING`, `north`) | `PLUMBING` matches `plumbing`; `north` returns `[]` for `north-district` | Not yet run |
| Postman: Validation & error statuses (`400`, `404`, `409`) | 400 on invalid input/missing body, 404 on missing ID/owner, 409 on duplicate email | Not yet run |

## Postman Collection

1. Open Postman and click **Import**, then select [`postman/HomeRepairServiceHub.postman_collection.json`](postman/HomeRepairServiceHub.postman_collection.json).
2. The collection defines a `baseUrl` collection variable defaulting to `http://localhost:8080`.
3. Run the collection **from top to bottom against an empty database**: requests use fixed IDs (`/api/profiles/1`, `/api/listings/1`, `"ownerId": 1`), and running `"Create Sam Patel (201)"` a second time returns `409 Conflict` because `sam@example.test` already exists.

## Project Structure

![Project structure](project-structure.png)

```text
HomeRepairServiceHubb/
├── .gitignore
├── .mvn/wrapper/maven-wrapper.properties
├── mvnw / mvnw.cmd
├── pom.xml
├── project-structure.png
├── README.md
├── postman/
│   └── HomeRepairServiceHub.postman_collection.json
└── src/
    ├── main/
    │   ├── java/edu/sst/homerepairservicehub/
    │   │   ├── HomeRepairServiceHubApplication.java
    │   │   ├── controller/
    │   │   │   ├── CustomerProfileController.java
    │   │   │   └── RepairRequestController.java
    │   │   ├── dto/
    │   │   │   ├── CustomerProfileCreateRequest.java
    │   │   │   ├── CustomerProfilePatchRequest.java
    │   │   │   ├── CustomerProfileReplaceRequest.java
    │   │   │   ├── CustomerProfileResponse.java
    │   │   │   ├── RepairRequestCreateRequest.java
    │   │   │   ├── RepairRequestPatchRequest.java
    │   │   │   ├── RepairRequestReplaceRequest.java
    │   │   │   └── RepairRequestResponse.java
    │   │   ├── entity/
    │   │   │   ├── CustomerProfile.java
    │   │   │   └── RepairRequest.java
    │   │   ├── repository/
    │   │   │   ├── CustomerProfileRepository.java
    │   │   │   └── RepairRequestRepository.java
    │   │   └── service/
    │   │       ├── CustomerProfileService.java
    │   │       ├── RepairRequestService.java
    │   │       └── TagNormalizer.java
    │   └── resources/
    │       └── application.properties
    └── test/
        └── java/edu/sst/homerepairservicehub/
            ├── controller/
            │   ├── CustomerProfileControllerTest.java
            │   └── RepairRequestControllerTest.java
            └── service/
                ├── CustomerProfileServiceTest.java
                └── RepairRequestServiceTest.java
```

## Known Limitations

- **No global exception handler**: There is no `@RestControllerAdvice` / `@ControllerAdvice`; errors rely on Spring Boot's default error handling and `ResponseStatusException` thrown from services.
- **No authentication or authorization**: All endpoints under `/api/profiles` and `/api/listings` are unauthenticated.
- **No pagination**: `findAll`, `searchByTag`, and `findByOwnerId` return full `List<...>` responses.
- **Case-sensitive DB unique constraint on `email`**: `CustomerProfile.email` uses `@Column(nullable = false, unique = true)`, so PostgreSQL enforces case-sensitive uniqueness while case-insensitive conflict detection (`409 Conflict`) is enforced at the service layer via `findByEmailIgnoreCase`.
