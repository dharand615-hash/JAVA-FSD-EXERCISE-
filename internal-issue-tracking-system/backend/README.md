# Internal Issue Tracking System – Backend (FSD-03)

A Spring Boot REST API for employees to report issues and administrators to manage issue status. Data is persisted in MongoDB; APIs use JWT bearer authentication and role-based authorization.

## Requirements implemented

- EMPLOYEE registration and login; every public registration creates an EMPLOYEE account.
- Initial ADMIN account is created from environment variables at application startup.
- JWT authentication for protected API routes.
- Employees can create issues and view only their own issues.
- Administrators can view all issues and update issue status.
- Status transitions are enforced by the backend: `OPEN -> IN_PROGRESS -> RESOLVED`. Skipping, repeating, or reversing a transition is rejected.
- Passwords are stored as BCrypt hashes. Secrets and database credentials are read from environment variables.

## Technology

Java 21, Spring Boot 3.5.7, Spring Security, Spring Data MongoDB, MongoDB Atlas, JWT (JJWT), Maven.

## Database collections

### `users`

`_id`, `name`, `email` (unique), `password` (BCrypt hash), `role` (`EMPLOYEE` or `ADMIN`).

### `issues`

`_id`, `title`, `description`, `createdByEmail`, `createdByName`, `status`, `createdAt`, `updatedAt`.

## Configure and run (PowerShell)

1. Install/use JDK 21 or later and Maven 3.9 or later.
2. Create a MongoDB Atlas database user and allow your current IP address in Atlas Network Access. Copy the application's connection string from Atlas and replace the username, password, and database name.
3. From this project folder, set environment variables in PowerShell. Generate a fresh JWT secret with the command shown below.

```powershell
$env:MONGODB_URI = "mongodb+srv://<db-user>:<db-password>@<cluster-host>/internal_issue_tracking?retryWrites=true&w=majority"
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$bytes = New-Object byte[] 32
$rng.GetBytes($bytes)
$env:JWT_SECRET = [Convert]::ToBase64String($bytes)
$rng.Dispose()
$env:ADMIN_EMAIL = "admin@example.com"
$env:ADMIN_PASSWORD = "ChangeThisToAStrongPassword123!"
$env:ADMIN_NAME = "System Administrator"
$env:CORS_ALLOWED_ORIGINS = "http://localhost:5173,http://localhost:3000"
```

Replace all example credentials with your own. Keep these values in your terminal or deployment environment; never commit them to GitHub.

4. Start the application:

```powershell
mvn clean spring-boot:run
```

The API runs at `http://localhost:8080`. Check `http://localhost:8080/api/health`.

## API endpoints

| Method | Endpoint | Permission | Purpose |
|---|---|---|---|
| POST | `/api/auth/register` | Public | Register an EMPLOYEE |
| POST | `/api/auth/login` | Public | Login; returns JWT |
| GET | `/api/auth/me` | Authenticated | Current user profile |
| POST | `/api/issues` | EMPLOYEE | Create an issue; starts as OPEN |
| GET | `/api/issues` | EMPLOYEE / ADMIN | Employee sees own issues; admin sees all |
| GET | `/api/issues/{id}` | Owner / ADMIN | Get one issue |
| PATCH | `/api/issues/{id}/status` | ADMIN | Advance issue status |

### Example request bodies

Register:

```json
{"name":"Employee One","email":"employee@example.com","password":"EmployeePass123"}
```

Login:

```json
{"email":"employee@example.com","password":"EmployeePass123"}
```

Create issue:

```json
{"title":"Unable to access email","description":"The company email portal shows an access error."}
```

Advance status (admin only):

```json
{"status":"IN_PROGRESS"}
```

Then, after work is completed:

```json
{"status":"RESOLVED"}
```

For protected requests, send the login token in the header:

`Authorization: Bearer <JWT_TOKEN>`

## Quick Postman test order

1. `POST /api/auth/register` – create an employee.
2. `POST /api/auth/login` – copy the returned `token`.
3. `POST /api/issues` with the employee token – create an OPEN issue.
4. `GET /api/issues` with the employee token – confirm it is listed.
5. Log in using the ADMIN_EMAIL and ADMIN_PASSWORD configured above.
6. Use the admin token to `GET /api/issues`, then `PATCH /api/issues/{id}/status` to `IN_PROGRESS` and then `RESOLVED`.
7. Try `OPEN` directly to `RESOLVED` or a backward transition; expect HTTP 400. Try an employee status update; expect HTTP 403.

## Submission checklist

- [ ] Set real Atlas URI, JWT secret, and admin credentials as environment variables.
- [ ] Run `mvn clean package` successfully.
- [ ] Test employee and admin flows in Postman.
- [ ] Confirm `users` and `issues` collections contain the saved records in Atlas.
- [ ] Push source code and this README to GitHub. Do not push secrets.
- [ ] For the full assignment submission, add the live backend URL and frontend URL after deployment; the PDF also requires a frontend source folder and live frontend deployment.
