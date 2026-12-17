# ApprovalFlow · Stage 9 React frontend

This project contains the React client for the Stage 5 Spring Boot API. The API and MongoDB run separately. The ZIP includes source files, the npm lockfile and a production build in dist/.

## Start on Windows

1. Extract the ZIP. Open the frontend folder containing package.json in VS Code.
2. Use Node.js 22.12+ or Node.js 24. Open Terminal → New Terminal.
3. Check the API address below before signing in. Run these commands in PowerShell.

```powershell
npm.cmd ci
npm.cmd run dev
```

Open the Local URL printed by Vite, usually http://localhost:5173. Stop with Ctrl+C.

## Choose the API

The default API runs locally on port 8080. To change it, create .env.local beside package.json and restart Vite.

```dotenv
API_TARGET=http://localhost:8080
```

For Render, substitute your own HTTPS backend address without /api. Use the Stage 5 cookie and CSRF API. Check /api/auth/csrf through the Vite server if sign-in fails. A 401 from /api/users/me before login is expected. The sample buttons fill credentials for the guide's seeded database. They do not create accounts.

## Try the workflow

- As a user, create a draft and submit it. Copy the request number.
- As an administrator, find the pending request and assign an active reviewer.
- As that reviewer, open the request and approve or reject it.
- As an administrator, close the decision and archive the closed request.

## Production build

Run `npm.cmd run build` then `npm.cmd run preview` to check the compiled app locally. For static hosting, configure an /api proxy to Spring Boot and route other unmatched paths to index.html. Opening the HTML file directly will not start the app.
