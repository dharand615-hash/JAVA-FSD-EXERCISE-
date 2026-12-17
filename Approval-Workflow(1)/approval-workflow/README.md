# Quick start on Windows

Extract the whole ZIP. Open the folder with pom.xml and double-click START-DEMO.bat.
Use Java 21. Wait for "Demo ready", then open http://localhost:8080/swagger-ui/index.html.
Keep the terminal open. If 8080 is busy, stop the other application first.

1. Expand GET /api/users, click Try it out and Execute. Expect 7 users.
2. Expand GET /api/requests and click Try it out. Enter 6744b0a1f1a2b3c4d5e6f004 in X-User-Id. Execute to see Asha's 5 visible requests.
3. Try POST /api/requests with the same ID and this body.

```json
{"title":"New laptop","description":"Laptop for new joiner","category":"IT","priority":"HIGH"}
```

Copy data.id from the result. Submit as Asha, assign as Priya to Ravi, approve as Ravi, then close and archive as Priya. Use the IDs in the table below.

The demo runs precompiled code with a temporary MongoDB-compatible server on loopback. It resets every time it starts. It ignores .env. Stop with Ctrl+C.
For macOS/Linux run `java -cp 'demo/classes:demo/lib/*' Demo` from this directory.
For source changes or persistent data, use Maven and MongoDB below. For Atlas, copy .env.example to .env, set MONGODB_URI with database approval_flow_db, and import both JSON arrays into their matching collections using Compass. Keep .env private. Run `mvn spring-boot:run` from this folder.
Use only for local practice because anyone can supply any user ID.

# Approval Workflow API — no-auth

Spring Boot 3.5.7 · Java 21 · MongoDB · springdoc OpenAPI. **No Spring Security, no login, no JWT.**

**Acting user:** every `/api/requests` call sends the id of the user who is acting in the
`X-User-Id` header. `RequestService` loads that user from `users`, rejects unknown (404) or
inactive (403) users, and applies the same role and ownership rules as the secured projects.
This is **not security**: anyone can send any id. Use this project to learn the layers,
MongoDB relations and the workflow before adding authentication.

MongoDB uses **only two collections**: `users` and `requests`. SLA, decision, user snapshots and history are embedded inside each request document.

## Run

Requires JDK 21+, Maven 3.9+, and Docker (or a local MongoDB on port 27017).

```bash
docker compose up -d                       # skip if MongoDB is already running

# import the sample data once into an empty approval_flow_db
mongoimport --uri="mongodb://localhost:27017/approval_flow_db" --collection=users    --jsonArray --file=sample-data/users.json
mongoimport --uri="mongodb://localhost:27017/approval_flow_db" --collection=requests --jsonArray --file=sample-data/requests.json

mvn spring-boot:run
```

- API: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui/index.html` (type the id into the `X-User-Id` field)
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

## Seeded users (use the id in `X-User-Id`)

| X-User-Id | Name | Role | Active |
|---|---|---|---|
| 6744b0a1f1a2b3c4d5e6f001 | Priya Sharma | ADMIN | yes |
| 6744b0a1f1a2b3c4d5e6f002 | Ravi Kumar | REVIEWER | yes |
| 6744b0a1f1a2b3c4d5e6f003 | Meena Iyer | REVIEWER | yes |
| 6744b0a1f1a2b3c4d5e6f004 | Asha Nair | USER | yes |
| 6744b0a1f1a2b3c4d5e6f005 | Karthik Raj | USER | yes |
| 6744b0a1f1a2b3c4d5e6f006 | Divya Menon | USER | yes |
| 6744b0a1f1a2b3c4d5e6f007 | Suresh Babu | USER | **no** (returns 403) |

## Quick test (curl)

```bash
curl -s localhost:8080/api/users
curl -s localhost:8080/api/requests -H "X-User-Id: 6744b0a1f1a2b3c4d5e6f004"
```

## Endpoints

| Method | Endpoint | Who (X-User-Id) | Purpose |
|---|---|---|---|
| POST | `/api/users` | no header | Create a user (name, email, role) |
| GET | `/api/users` | no header | Paginated users |
| GET | `/api/users/{id}` | no header | One user |
| PUT | `/api/users/{id}` | no header | Update name/email |
| PATCH | `/api/users/{id}/active` | no header | Activate/deactivate |
| POST | `/api/requests` | any active user | Create DRAFT request |
| GET | `/api/requests` | any (USER sees own only) | Filter + paginate |
| GET | `/api/requests/by-user/{userId}` | own id, or REVIEWER/ADMIN | Requests by creator |
| GET | `/api/requests/{id}` | creator, REVIEWER, ADMIN | Get one |
| PUT | `/api/requests/{id}` | creator | Update DRAFT |
| POST | `/api/requests/{id}/submit` | creator | DRAFT → PENDING |
| PATCH | `/api/requests/{id}/assign/{reviewerId}` | ADMIN | Assign reviewer |
| POST | `/api/requests/{id}/approve` | REVIEWER/ADMIN | PENDING/ESCALATED → APPROVED |
| POST | `/api/requests/{id}/reject` | REVIEWER/ADMIN | PENDING/ESCALATED → REJECTED |
| POST | `/api/requests/{id}/escalate` | REVIEWER/ADMIN | PENDING → ESCALATED after SLA due date |
| POST | `/api/requests/{id}/close` | ADMIN | APPROVED/REJECTED → CLOSED |
| POST | `/api/requests/{id}/archive` | ADMIN | Archive CLOSED |
| DELETE | `/api/requests/{id}` | creator or ADMIN | Soft-delete DRAFT |

## HTTP status codes
`400` validation / invalid state / missing `X-User-Id` · `403` inactive acting user, wrong role or not the owner · `404` not found (request, user or URL) · `405` wrong method · `409` duplicate unique value. Every error uses the same `ApiErrorResponse` JSON, built by `GlobalExceptionHandler`.

## Design notes
- `User` → `users`, `ApprovalRequest` → `requests`. Enums are stored as their names; `Instant` maps to BSON Date.
- `createdBy.userId`, `assignedReviewer.userId` and actor ids are stored as ObjectId (same as the sample data) via `@Field(targetType = FieldType.OBJECT_ID)`.
- `passwordHash` stays in `User` so imported documents keep it, but nothing reads it and no response DTO contains it.
- Creator and reviewer identity come from `X-User-Id`, never from the request body.
- `RequestNumberService` uses year + UUID suffix (no counter collection); unique indexes exist on `users.email` and `requests.requestNo`.
- List filtering/pagination is done in memory for readability; use `MongoTemplate` queries for large data.

## Layers
`controller` → `service` → `repository` → MongoDB. `dto` = API contracts, `mapper` = model → DTO, `exception` = global error mapping, `model` = the two documents and their embedded types.
