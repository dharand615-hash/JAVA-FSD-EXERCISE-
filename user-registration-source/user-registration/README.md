# User Registration API

Spring Boot 3.5.7 • Java 21 • Maven

## Start on Windows

1. Extract the entire ZIP. Open the folder containing pom.xml in VS Code.
2. Run `java -version` to check for JDK 21. Run `mvn -version` to check Maven.
3. Run `.\run.bat` in PowerShell. Keep that terminal open.
4. After the startup message, open http://127.0.0.1:8080/swagger-ui/index.html
5. Stop the app with Ctrl+C. If 8080 is busy, run `mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8081` and change the browser port too.

The launcher uses Maven and requires internet for the first run. No database is needed.
On Linux or macOS use `mvn spring-boot:run`.

## Try the API

In Swagger expand POST /api/users/register, choose Try it out, paste this example and click Execute.

```json
{
  "firstName": "Anu",
  "lastName": "K",
  "email": "anu@example.com",
  "password": "DemoOnly123!",
  "mobileNumber": "9876543210"
}
```

Expect 201 and a user ID under data.id. Use that ID in the routes below.

| Method | Path | Result |
|---|---|---|
| GET | /api/users | List all users |
| GET | /api/users/{id} | Read one user |
| PUT | /api/users/{id} | Send the same four profile fields without password |
| DELETE | /api/users/{id} | Remove a user |

Duplicate emails return 409, invalid fields return 400 and missing users return 404.
OpenAPI JSON is at http://127.0.0.1:8080/v3/api-docs.

This local teaching project has no login or access controls. Use fictional data.
Passwords are hashed with BCrypt. The ArrayList clears when the app stops.

## Work from source

Use JDK 21 and Maven with internet access for the first build. Stop the running app first.
Run `mvn clean test` for the integration tests and `mvn spring-boot:run` to run your edited code.
Run `mvn clean package` to build a standalone executable JAR in target/.
