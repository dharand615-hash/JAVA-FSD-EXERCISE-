# Checks for the bundled JAR

Compiled 50 Java files using Java 21 with Lombok. Maven could not verify the repository certificate in the build environment. The included JAR was assembled directly using Spring Boot Loader 3.5.7 and individually downloaded runtime dependencies. The Maven build remains unverified.

Tested the included JAR against local MongoDB 7.0.14 with 7 users and 13 requests. Verified login for all three roles, CSRF rejection, denial of user access to the admin users list, request listing, creation, submission, assignment, reviewer approval, admin closure and archiving, logout and subsequent 401. Swagger UI, its JavaScript bundle and the OpenAPI JSON returned 200. Atlas and Windows were not tested.

Browser verification used Chromium with the supplied React distribution. User and reviewer request pages and the admin user list loaded after signing in and navigating directly. The frontend was packaged from the supplied dist folder with updated connection error text. npm rebuild was not tested.
