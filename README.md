# DevConnect API — Group A

Completed from the Group A DevConnect-2 starter, retaining its packages, entities and controller/service/repository layers. Java 17 and the included Maven wrapper are required.

## Run locally

From this directory in PowerShell:

```powershell
.\mvnw.cmd verify
.\mvnw.cmd spring-boot:run
```

On macOS/Linux use `./mvnw`. The API is at `http://localhost:8080`; `GET /health` checks startup. The default `local` profile uses a real file-backed H2 database under `data/` (ignored by Git), so records survive restarts. On an empty local database, the skill catalog is seeded with Java, Spring Boot and PostgreSQL (IDs 1, 2, 3 on a fresh database). Skills are reference data, not nested create requests.

## PostgreSQL alternative

Create a database and login locally, then set environment variables without adding credentials to source control:

```powershell
$env:SPRING_PROFILES_ACTIVE = 'postgres'
$env:DB_URL = 'jdbc:postgresql://localhost:5432/devconnecta'
$env:DB_USERNAME = '<your-local-user>'
$env:DB_PASSWORD = '<your-local-password>'
.\mvnw.cmd spring-boot:run
```

Hibernate creates/updates the schema. For PostgreSQL, populate the existing `skills` table with your catalog before sending skill IDs, for example:

```sql
INSERT INTO skills (name, category) VALUES
  ('Java', 'Language'), ('Spring Boot', 'Framework'), ('PostgreSQL', 'Database');
SELECT skill_id, name FROM skills ORDER BY skill_id;
```

Use the actual IDs returned by your database. No PostgreSQL server was available for verification here; the automated tests use H2 through JPA. The starter's committed password was removed from current configuration; it remains in upstream Git history.

## Endpoints

All paths below start with `/api/v1`.

| Method | Path | Result |
|---|---|---|
| POST | /developers | Create developer: 201 and Location header |
| GET | /developers | All developer DTOs |
| GET | /developers/{id} | One developer DTO |
| PUT | /developers/{id} | Replace editable developer fields |
| PATCH | /developers/{id} | Update supplied non-null fields |
| GET | /developers/search?skill=Java | Exact, case-insensitive skill search |
| POST | /projects | Create project: 201 and Location header |
| GET | /projects | All project DTOs |
| GET | /projects/{id} | One project DTO |
| PUT | /projects/{id} | Replace editable project fields |
| PATCH | /projects/{id} | Update supplied non-null fields |
| GET | /projects/search?skill=Java | Exact, case-insensitive tech-stack search |
| GET | /projects/developers/{id} | Projects owned by or joined by this developer |

Successful reads/updates return 200. Empty lists/searches return `[]` with 200; an unknown developer for the projects-by-developer route returns 404. Missing records or referenced IDs return 404. Duplicate email (case-insensitive), phone, or project membership returns 409. Invalid required fields, incompatible owner role, malformed JSON or unknown/generated request properties return 400.

## DTO contracts

Create and PUT share a request DTO because their editable fields, required values and replacement defaults are identical. PATCH has its own DTO. GET inputs are path/query parameters only.

| Developer request field | Contract |
|---|---|
| name | Required nonblank string, up to 100 characters |
| email | Required nonblank string, up to 255; trimmed, stored lowercase, unique |
| phoneNumber | Required nonblank string, up to 16; trimmed and unique |
| bio | Required nonblank string, up to 2000 |
| yearsOfExperience | Required finite number from 0 to 60 |
| githubUrl, linkedInUrl | Optional strings |
| skillIds | Optional array of existing skill IDs; repeated IDs are collapsed |

| Project request field | Contract |
|---|---|
| projectTitle | Required nonblank string, up to 255 |
| description | Required nonblank string, up to 2000 |
| ownerId | Required existing developer ID |
| githubUrl | Optional string |
| techStackIds | Optional array of existing skill IDs; repeated IDs are collapsed |
| members | Optional array of `{developerId, role}`; each developer may appear once |

Roles: `OWNER`, `ADMIN`, `MENTOR`, `CONTRIBUTOR`. Only the developer identified by ownerId may hold OWNER. Ownership is stored in the existing owner relationship, independently of membership: an owner need not be explicitly included in members. Changing ownerId also requires correcting any existing OWNER membership in the same request. Titles are not unique in the starter, so matching project titles are allowed.

PUT requires all mandatory scalar fields; omitted/null optional URLs become null and omitted/null collections become empty. PATCH leaves omitted **and explicit null** fields unchanged. A supplied collection replaces that entire collection; `[]` clears it. Use PUT with null/omitted optional values to clear URLs. An empty PATCH is a valid no-op. IDs, createdAt, updatedAt and joinedAt are server controlled. Retained memberships keep their joinedAt.

Developer responses contain `id, name, email, phoneNumber, bio, yearsOfExperience, githubUrl, linkedInUrl, skills, activeProjectCount, createdAt, updatedAt`. Skills are bounded `{id, name, category}` summaries. activeProjectCount counts owned projects, following the starter's definition; there is no project status field.

Project responses contain `id, projectTitle, description, ownerId, githubUrl, techStack, members, createdAt`. techStack uses the same skill summaries. Members contain only `developerId, role, joinedAt`. No persistence entities or recursive graphs are exposed. Timestamps use microsecond precision to match database storage.

Example developer create/PUT:

```json
{
  "name": "Kavya Shah",
  "email": "kavya@example.com",
  "phoneNumber": "+919876543210",
  "bio": "Backend developer",
  "yearsOfExperience": 2,
  "githubUrl": "https://github.com/example",
  "linkedInUrl": null,
  "skillIds": [1]
}
```

Example project create/PUT (substitute existing IDs):

```json
{
  "projectTitle": "DevConnect",
  "description": "A developer collaboration API",
  "ownerId": 1,
  "githubUrl": null,
  "techStackIds": [1, 2],
  "members": [{"developerId": 1, "role": "OWNER"}]
}
```

## Verification and request checklist

Import `postman/DevConnect.postman_collection.json` into Postman and run its requests in order against a fresh local database. It generates unique developer emails/phones and captures record IDs automatically. Set javaSkillId to your Java skill's actual ID if it differs from 1.

Automated tests in `src/test/java` exercise actual HTTP requests through controllers, DTO binding, services, JPA and H2:

- Developer/project create, list, retrieve, PUT, PATCH and unchanged-field checks.
- Matching/missing case-insensitive skill searches; collection deduplication.
- Owned and joined projects, including an owner also enrolled without duplicate results.
- Missing resources/references, duplicate email/phone/members, rollback after rejected updates.
- Owner transfers, membership changes/removal, immutable timestamps and response shapes.
- Unknown/generated fields rejected; explicit null, empty PATCH and empty collections.
- Separate complete application shutdown/restart against a temporary file database; both modules and relationships remain persisted.

Verified with `.\mvnw.cmd clean verify`: all 9 tests passed (8 HTTP integration scenarios and 1 application restart scenario), with zero failures or errors. Reports are generated in `target/surefire-reports`. Tests use isolated databases and do not modify your local records.

For a manual restart check: create records with Postman, stop and restart the app from the same directory, then rerun the GET-by-ID requests with the saved IDs.

## Submission

All required module operations are implemented. Completed repository: https://github.com/shahkavya23/DevConnect-API. The instructor starter is retained as the upstream remote. The submission form is https://forms.gle/q7ZYxrNwAwsBNYpT9; form submission is a separate step from publishing the source.
