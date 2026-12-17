# Internal Issue Tracking System — Frontend

React + Vite frontend for the Internal Issue Tracking System (FSD-03).

## Features

- Employee registration and sign-in (`POST /api/auth/register`, `POST /api/auth/login`)
- JWT bearer authentication with automatic session validation (`GET /api/auth/me`)
- Live backend connectivity indicator (`GET /api/health`)
- Role-based workspaces for `EMPLOYEE` and `ADMIN`
- Employees: raise new issues, search/filter personal issues, inspect full issue details
- Administrators: inspect all reported issues in **List** or **Board** view, and advance issue status strictly along `OPEN → IN_PROGRESS → RESOLVED`

## Environment configuration

Copy `.env.example` to `.env` if needed (already configured for local development):

```env
VITE_API_URL=http://localhost:8080
```

Both `VITE_API_URL` and `VITE_API_BASE_URL` are supported.

## Run locally (PowerShell)

```powershell
npm.cmd install
npm.cmd run dev
```

Open `http://localhost:5173` in your browser while the Spring Boot backend runs on `http://localhost:8080`.

## Production build

```powershell
npm.cmd run build
```
