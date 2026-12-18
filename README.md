# Home Repair Service Hub (Lab 02)

Spring Boot REST API for managing `CustomerProfile` and `RepairRequest` records backed by PostgreSQL and Spring Data JPA.

## Setup & Database Configuration

### 1. Prerequisites
- Java 25
- PostgreSQL running locally on port `5432`

### 2. Create the Database
Create an empty PostgreSQL database (for example, `homerepairhub`):

```sql
CREATE DATABASE homerepairhub;
```

### 3. Configure Database Credentials (Kept Out of Git)
`src/main/resources/application.properties` reads connection settings from environment variables or an optional gitignored local file (`src/main/resources/application-local.properties` or `.env`):

```properties
DB_NAME=homerepairhub
DB_USERNAME=postgres
DB_PASSWORD=<your-local-password>
```

Using PowerShell:
```powershell
$env:DB_NAME="homerepairhub"
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="<your-local-password>"
.\mvnw.cmd spring-boot:run
```

Alternatively, create `src/main/resources/application-local.properties` (already listed in `.gitignore`):
```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/homerepairhub
spring.datasource.username=postgres
spring.datasource.password=<your-local-password>
```

Hibernate uses `spring.jpa.hibernate.ddl-auto=update`, so tables are created automatically and data persists across application restarts.

## DTO & Design Decisions

1. **Tag storage (`@ElementCollection`)**:
   - `CustomerProfile.areaTags` and `RepairRequest.categoryTags` are stored as `Set<String>` with `@ElementCollection` join tables rather than comma-separated strings.
   - This guarantees exact, case-insensitive tag matching (`LOWER(t) = LOWER(:tag)`) so searching for `north` does **not** match `north-district`.
2. **Explicit `null` handling in `PATCH`**:
   - Both `CustomerProfilePatchRequest` and `RepairRequestPatchRequest` treat `null` fields (whether omitted or explicitly sent as `null` in JSON) as **no change**.
   - Non-null string fields are validated so blank strings (e.g. `""` or `"   "`) or malformed emails are rejected with `400 Bad Request`.
3. **Changing `ownerId` in `RepairRequest` `PUT` / `PATCH`**:
   - `RepairRequestReplaceRequest` requires `ownerId` as part of the full resource state and allows reassigning a repair request to another existing `CustomerProfile`.
   - `RepairRequestPatchRequest` also allows updating `ownerId` when a non-null `ownerId` is supplied.
   - In both cases, if the target `ownerId` does not exist, the API returns `404 Not Found`.
4. **Transaction-scoped DTO mapping**:
   - Entities are mapped to `*Response` DTOs inside `@Transactional` service methods so lazy `@ElementCollection` tags and `@ManyToOne` owner references never fail outside the persistence context, and entities are never exposed directly from controllers.

## API Endpoints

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
- `PATCH /api/profiles/{id}` (`200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict`)
- `GET /api/profiles/search?tag=north-district` (`200 OK`)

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
- `PATCH /api/listings/{id}` (`200 OK`, `400 Bad Request`, `404 Not Found`)
- `GET /api/listings/search?tag=plumbing` (`200 OK`)
- `GET /api/listings/by-owner/{ownerId}` (`200 OK`, `404 Not Found`)

## Verification & Postman Collection

Import [`postman/HomeRepairServiceHub.postman_collection.json`](postman/HomeRepairServiceHub.postman_collection.json) into Postman to run through the full verification checklist:

- [ ] Create, list, get by ID, replace, patch, and search for `CustomerProfile` (`Sam Patel`, `sam@example.test`)
- [ ] Create, list, get by ID, replace, patch, search, and by-owner lookup for `RepairRequest` (`Leaking kitchen tap`)
- [ ] Restart the application and confirm persisted PostgreSQL records remain available
- [ ] Verify case-insensitive exact tag search (`PLUMBING` matches `plumbing`; `north` returns `[]` for `north-district`)
- [ ] Verify `400` on blank fields, invalid email, or missing body
- [ ] Verify `404` on missing profile/request ID, creating a request for an unknown owner, and `GET /api/listings/by-owner/{ownerId}` for an unknown owner
- [ ] Verify `409` on duplicate email (including different casing), while `PUT`/`PATCH` keeping the record's own email succeeds
