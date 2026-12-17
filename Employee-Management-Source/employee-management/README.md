# Employee Management System

This local training API uses Spring Boot 3.5.7, Java 21 and an in-memory ArrayList. Swagger UI provides the interactive interface. Use fictional data only. Anyone with local access can change records. Restarting clears all employees.

## Start from source

Install JDK 21 and Maven. Open the folder containing pom.xml in VS Code and run `mvn spring-boot:run` in Terminal. Visit http://127.0.0.1:8080/swagger-ui/index.html after startup. Press Ctrl+C to stop.

## Try the API

Expand POST /api/employees in Swagger and click **Try it out**. Replace the entire request body with the contents of employee.json. Choose today or a future joiningDate in YYYY-MM-DD format. Click **Execute**. Expect 201 with an employeeId. Use that ID in the following operations.

| Method | Path | Result |
| --- | --- | --- |
| POST | /api/employees | Create a record |
| GET | /api/employees | List all records |
| GET | /api/employees/1 | Find ID 1 |
| GET | /api/employees/department/IT | Filter by department |
| GET | /api/employees/type/FULL_TIME | Filter by employment type |
| PUT | /api/employees/1 | Replace all fields using the same JSON format |
| DELETE | /api/employees/1 | Delete ID 1 |

A repeated email or mobile returns 409. Missing IDs return 404. Invalid fields return 400. Employees must be at least 18. Minimum salary is 10000. Provide 1 to 5 skills, a 10-digit mobile and a 6-digit PIN. Valid departments are IT, HR, FINANCE, MARKETING, SALES and OPERATIONS. Types are FULL_TIME, PART_TIME and CONTRACT. Gender accepts MALE, FEMALE and OTHER.

Run python smoke.py against a fresh server for integration checks.
