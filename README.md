# DevConnect API — Lab 01 Submission

## Group
- **Assigned Group**: Group C (starter: `https://github.com/ayushsharmasst/DevConnectGroupC`)
- **Submitted Repository**: `https://github.com/arif04102007/DevConnect`

---

## Setup & Database Instructions

1. **Prerequisites**:
   - Java 17+
   - Maven (or included `./mvnw` wrapper)
   - PostgreSQL

2. **Create the PostgreSQL Database**:
   ```sql
   CREATE DATABASE devconnectc;
   ```

3. **Configure Credentials (No Secrets Committed)**:
   `src/main/resources/application.properties` reads `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` from environment variables or an optional gitignored `src/main/resources/application-local.properties`.

   - **Option A — Local properties file** (`src/main/resources/application-local.properties`, gitignored):
     ```properties
     spring.datasource.url=jdbc:postgresql://localhost:8888/devconnectc
     spring.datasource.username=postgres
     spring.datasource.password=<your_password>
     ```
   - **Option B — Environment variables**:
     ```bash
     export DB_URL=jdbc:postgresql://localhost:5432/devconnectc
     export DB_USERNAME=devconnect_c
     export DB_PASSWORD=<your_password>
     ```

4. **Run the Application**:
   ```bash
   ./mvnw spring-boot:run
   ```
   The API starts on `http://localhost:8080` and Hibernate (`ddl-auto=update`) automatically creates/updates the schema.

---

## Endpoint List

### Health
| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/health` | Service health check |
| `GET` | `/api/v1/status` | Service metadata & timestamp |

### Developer Module (`/api/v1/developers`)
| Method | Endpoint | Description | Status Codes |
|---|---|---|---|
| `POST` | `/api/v1/developers` | Create a developer profile | `201`, `400`, `409` |
| `GET` | `/api/v1/developers` | List all developer profiles | `200` |
| `GET` | `/api/v1/developers/{id}` | Retrieve a developer by ID | `200`, `404` |
| `PUT` | `/api/v1/developers/{id}` | Full update of a developer profile | `200`, `400`, `404`, `409` |
| `PATCH` | `/api/v1/developers/{id}` | Partial update of a developer profile | `200`, `404`, `409` |
| `GET` | `/api/v1/developers/search?skill=...` | Case-insensitive skill search | `200` |

### Project Module (`/api/v1/projects`)
| Method | Endpoint | Description | Status Codes |
|---|---|---|---|
| `POST` | `/api/v1/projects` | Create a project | `201`, `400`, `404`, `409` |
| `GET` | `/api/v1/projects` | List all projects | `200` |
| `GET` | `/api/v1/projects/{projectId}` | Retrieve a project by ID | `200`, `404` |
| `PUT` | `/api/v1/projects/{projectId}` | Full update of a project | `200`, `400`, `404`, `409` |
| `PATCH` | `/api/v1/projects/{projectId}` | Partial update of a project | `200`, `404`, `409` |
| `GET` | `/api/v1/projects/search?skill=...` | Case-insensitive search across `skills` & `techStack` | `200` |
| `GET` | `/api/v1/projects/developer/{developerId}` | List projects owned or joined by a developer | `200`, `404` |

---

## Request / Response Field Descriptions

### Developer Module
- **`CreateDeveloperRequest` (`POST`)**:
  - `name` (String, required), `email` (String, required, unique), `phoneNumber` (String, required, unique), `bio` (String, required)
  - `city` (String, optional), `yearsOfExperience` (Integer, optional), `githubUrl` (String, optional), `linkedInUrl` (String, optional), `skills` (List&lt;String&gt;, optional)
- **`ReplaceDeveloperRequest` (`PUT`)**:
  - `name`, `email`, `phoneNumber`, `bio` (required); `city`, `yearsOfExperience` (Double), `githubUrl`, `linkedInUrl`, `skills` (List&lt;String&gt;). Replaces all mutable fields; `id` and `createdAt` remain server-controlled.
- **`UpdateDeveloperRequest` (`PATCH`)**:
  - Same mutable fields as `ReplaceDeveloperRequest`, all optional.
  - **Null / omitted handling**: Both omitted fields and explicit `null` values are left unchanged on the existing entity.
- **`DeveloperResponse` (Single & List)**:
  - `id`, `name`, `email`, `phoneNumber`, `bio`, `city`, `yearsOfExperience`, `githubUrl`, `linkedInUrl`, `skills` (List&lt;String&gt;), `ownedProjects` (List of bounded `ProjectSummaryResponse`: `projectId`, `projectTitle`, `gitHubUrl`), `createdAt`, `updatedAt`.

### Project Module
- **`CreateProjectRequest` (`POST`) & `ReplaceProjectRequest` (`PUT`)**:
  - `projectTitle` (String, required, unique per owner), `projectDescription` (String, required), `ownerId` (Long, required, resolved from `DeveloperRepository`)
  - `skills` (List&lt;String&gt;, optional), `techStack` (List&lt;String&gt;, optional, resolved/created in `SkillRepository`), `gitHubUrl` (String, optional), `memberIds` (List&lt;Long&gt;, optional, resolved to `ProjectMember` records)
  - `PUT` replaces all mutable fields while preserving `projectId` and `projectCreatedAt`.
- **`UpdateProjectRequest` (`PATCH`)**:
  - Same mutable fields as `ReplaceProjectRequest`, all optional.
  - **Null / omitted handling**: Both omitted fields and explicit `null` values are left unchanged on the existing entity.
- **`ProjectResponse` (Single & List)**:
  - `projectId`, `projectTitle`, `projectDescription`, `owner` (bounded `DeveloperSummaryResponse`: `id`, `name`, `email`), `skills` (List&lt;String&gt;), `techStack` (List&lt;String&gt;), `gitHubUrl`, `members` (List of bounded `ProjectMemberSummaryResponse`: `developerId`, `developerName`, `role`, `joinedAt`), `projectCreatedAt`.

---

## Checks Performed
- **Unit / Context Test**: Ran `./mvnw test` (`DevConnectApplicationTests` passed: `Tests run: 1, Failures: 0, Errors: 0, Skipped: 0`).
- **End-to-End API & Database Verification**:
  - Created developers and projects via `POST` (`201 Created`) and verified records in PostgreSQL (`devconnectc`).
  - Verified `GET` all (`200 OK`), `GET` by ID (`200 OK`), and unknown IDs (`404 Not Found`).
  - Verified `PUT` full replacement and `PATCH` partial updates confirming untouched fields remained unchanged.
  - Verified case-insensitive skill searches for matching (`200 OK` with results) and non-matching (`200 OK` with `[]`) skills.
  - Verified `GET /api/v1/projects/developer/{developerId}` returns both owned and joined projects without duplicates (`404 Not Found` for unknown developer).
  - Verified conflict handling (`409 Conflict`) for duplicate developer email/phone and duplicate project title per owner.
  - Restarted the Spring Boot application and confirmed all changes persisted in PostgreSQL and response JSON matched DTO contracts without recursive entity graphs.

---

## Incomplete Work
None — all required Developer and Project endpoints, DTOs, mappers, service logic, repository queries, and Postman collection are complete.

---

## Postman Collection
Import [`postman_collection.json`](./postman_collection.json) into Postman to test all Developer and Project endpoints.
