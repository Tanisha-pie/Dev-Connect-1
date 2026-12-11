# DevConnect API — Lab 01 (Group A)

Spring Boot REST API for the **Developer** and **Project** modules built from the Group A starter repository (`github.com/ayushsharmasst/DevConnect-2`).

## Group & Tech Stack
- **Group:** Group A
- **Java / Spring Boot:** Java 17, Spring Boot 4.1.2 (WebMVC, Spring Data JPA, Hibernate, Bean Validation)
- **Database:** PostgreSQL (production/local runtime), H2 in PostgreSQL compatibility mode (automated integration tests)

## Setup & Database Configuration

1. Create a local PostgreSQL database and user (no credentials are committed to this repository):
   ```sql
   CREATE USER devconnect_a WITH PASSWORD 'your_local_password';
   CREATE DATABASE devconnecta OWNER devconnect_a;
   ```
2. Configure connection settings via environment variables (or a gitignored `src/main/resources/application-local.properties` activated with `--spring.profiles.active=local`):
   - `DB_URL` (default: `jdbc:postgresql://localhost:5432/devconnecta`)
   - `DB_USERNAME` (default: `devconnect_a`)
   - `DB_PASSWORD` (required for local PostgreSQL)
3. Start the application:
   ```powershell
   $env:DB_PASSWORD="your_local_password"
   .\mvnw.cmd spring-boot:run
   ```
4. On first startup, `SkillDataInitializer` seeds 8 baseline skills (`Java`, `Spring Boot`, `PostgreSQL`, `Docker`, `React`, `Python`, `REST API`, `Kubernetes`) if the `skills` table is empty.

## API Endpoints

### Health
- `GET /health` — Plain-text health check
- `GET /api/v1/status` — Application status metadata

### Developers (`/api/v1/developers`)
| Method | Path | Description | Status Codes |
|---|---|---|---|
| `POST` | `/api/v1/developers` | Create a developer | `201`, `400`, `404`, `409` |
| `GET` | `/api/v1/developers` | List all developers | `200` |
| `GET` | `/api/v1/developers/{id}` | Retrieve developer by ID | `200`, `404` |
| `PUT` | `/api/v1/developers/{id}` | Full replacement update | `200`, `400`, `404`, `409` |
| `PATCH` | `/api/v1/developers/{id}` | Partial update | `200`, `400`, `404`, `409` |
| `GET` | `/api/v1/developers/search?skill=...` | Search developers by skill (`name` and `count` optional) | `200`, `400` |

### Projects (`/api/v1/projects`)
| Method | Path | Description | Status Codes |
|---|---|---|---|
| `POST` | `/api/v1/projects` | Create a project | `201`, `400`, `404`, `409` |
| `GET` | `/api/v1/projects` | List all projects | `200` |
| `GET` | `/api/v1/projects/{id}` | Retrieve project by ID | `200`, `404` |
| `PUT` | `/api/v1/projects/{id}` | Full replacement update | `200`, `400`, `404`, `409` |
| `PATCH` | `/api/v1/projects/{id}` | Partial update | `200`, `400`, `404`, `409` |
| `GET` | `/api/v1/projects/search?skill=...` | Search projects by tech-stack skill | `200`, `400` |
| `GET` | `/api/v1/projects/developers/{id}` | List projects owned by or including a developer | `200`, `404` |

## Request & Response DTO Contracts

### Developer DTOs
- **`CreateDeveloperRequestDTO` / `UpdateDeveloperRequestDTO`**:
  - Required: `name` (2–100 chars), `email` (unique), `phoneNumber` (E.164 format, unique), `bio`, `yearsOfExperience` (0–60).
  - Optional: `githubUrl`, `linkedInUrl`, `skillIds` (`List<Long>`), `skills` (`List<String>`).
  - On `PUT`, all fields are replaced (omitted optional fields overwrite previous values).
- **`PatchDeveloperRequestDTO`**:
  - All fields optional; omitted fields stay unchanged.
  - Explicit `null` on required fields (`name`, `email`, `phoneNumber`, `bio`) returns `400 Bad Request`.
  - Explicit `null` on nullable fields (`githubUrl`, `linkedInUrl`, `yearsOfExperience`, `skillIds`/`skills`) clears the field.
- **`DeveloperResponseDTO`**:
  - Returns `id`, `name`, `email`, `bio`, `yearsOfExperience`, `githubUrl`, `linkedinUrl`, `skills` (sorted `List<String>`), `activeProjectCount`, `createdAt`, `updatedAt`.
  - Server-controlled fields (`id`, `createdAt`, `updatedAt`) are never accepted from requests; `phoneNumber` is omitted from responses.

### Project DTOs
- **`CreateProjectRequestDTO` / `UpdateProjectRequestDTO`**:
  - Required: `projectTitle` (2–150 chars), `description`, `ownerId` (`Long` developer ID).
  - Optional: `githubUrl`, `techStackIds` (`List<Long>`), `techStack` (`List<String>`), `members` (`List<{ developerId, role }>`).
  - Duplicate project title for the same owner or duplicate `githubUrl` returns `409 Conflict`.
  - The project owner is always ensured membership with `OWNER` role (unless explicitly assigned another role in `members`).
- **`PatchProjectRequestDTO`**:
  - Omitted fields stay unchanged.
  - Explicit `null` on required fields (`projectTitle`, `description`, `ownerId`) returns `400 Bad Request`.
  - Explicit `null` on `githubUrl` clears it; providing `techStack`/`techStackIds` or `members` replaces the respective collection.
- **`ProjectResponseDTO`**:
  - Returns `id`, `projectTitle`, `description`, `githubUrl`, bounded `owner` (`DeveloperSummaryDTO`: `id`, `name`, `email`, `githubUrl`), `techStack` (sorted `List<String>`), `members` (`List<ProjectMemberSummaryDTO>`: `developerId`, `developerName`, `role`, `joinedAt`), and `createdAt`.

## Postman Collection
Import [DevConnect.postman_collection.json](postman/DevConnect.postman_collection.json) into Postman to exercise all endpoints, including create, list, get by ID, PUT, PATCH, skill search (matching and nonmatching), projects by developer ID, 404 unknown ID, and 409 conflict scenarios.

## Verification Performed
- Ran full Spring Boot integration test suite (`.\mvnw.cmd test`) against H2 in PostgreSQL mode (`DevConnectApiIntegrationTests` and `DevConnectApplicationTests`) covering all Developer and Project CRUD, PUT, PATCH, skill search, projects-by-developer, conflict (`409`), validation (`400`), and not-found (`404`) paths.
- **Note on local PostgreSQL verification:** Local PostgreSQL 16 was detected running on `localhost:5432`, but the `devconnecta` database/user credentials were not pre-configured on this machine, so persistence was verified via the automated H2-PostgreSQL integration suite rather than live local PostgreSQL startup. Configure `DB_PASSWORD` (or `application-local.properties`) and run `.\mvnw.cmd spring-boot:run` to verify against your local PostgreSQL instance.
