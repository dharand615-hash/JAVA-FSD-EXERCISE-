# Verification

Compiled all 38 application source files using the Java 21 compiler and Lombok. Tested the bundled Java demo on Linux using mongo-java-server with 7 users and 13 requests. Swagger HTML, JavaScript and OpenAPI JSON returned HTTP 200. Missing user header returned 400 and inactive user returned 403. Admin saw 12 visible requests and Asha saw 5. Creation, editing, submission, assignment, approval, closure and archiving all passed over HTTP.

The Windows batch file, full Maven package build and persistent MongoDB connection were not verified. The demo uses a separate classpath and leaves the Maven project independent.
