# Job Alert Server

Backend for the Government Job Alert Platform. Java 21, Spring Boot, MySQL 8.
The React frontend is in the `job-alert-client` repo.

## Run
1. Copy `.env.example` to `.env` and fill in `DB_PASSWORD` (your MySQL password),
   `GOOGLE_CLIENT_ID` and `JWT_SECRET`.
   The `job_alert` database is created on first start.
2. Run `.\mvnw.cmd spring-boot:run`

- API: http://localhost:4000
- Swagger UI: http://localhost:4000/swagger-ui.html (set `SWAGGER_ENABLED=false` in production)

To run without MySQL, on a temporary in-memory database:
`.\mvnw.cmd spring-boot:test-run "-Dspring-boot.run.profiles=test"`

## Code structure
Hexagonal architecture. Everything is under `com.jobalert.server`:

```text
domain                     core business concepts, plain Java
  model                    main objects: User, UserStatus, GoogleAccount, Consent, Profile, Qualification
  exception                business errors
  policy                   business rules, such as eligibility (empty for now)
service                    what the app can do
  port/in                  interfaces for what the app offers: AuthUseCase, ConsentUseCase, ProfileUseCase
  port/out                 interfaces for what the app needs: UserRepository, ConsentRepository, ProfileRepository,
                           GoogleTokenPort
  command                  inputs to the use cases
  service                  the use cases: AuthServiceImpl, ConsentServiceImpl, ProfileServiceImpl
adapter                    connects the app to the outside world
  in/web                   controllers, error handling, route security
    dto                    JSON shapes of requests and responses
    security               login session token and cookie
  out/repository           saves and loads data
    entity                 JPA classes that match the tables
    mapper                 converts entity <-> domain model
  out/google               checks Google sign-in tokens
config                     Swagger and CORS settings
```

- Dependencies point inwards: adapter, then service, then domain.
- `domain` uses no frameworks. `service` may use only Spring's `@Service` and `@Transactional`.
- Classes in `adapter/out` are used only through `port/out`. JPA entities never leave `repository`.

`ArchitectureTests` fails the build when one of these rules is broken.

## Login
- `POST /auth/google` takes `{"credential": "<Google ID token>"}`, creates or updates the user and sets
  an httpOnly `session` cookie. `GET /auth/me` returns the user. `POST /auth/logout` clears the cookie.
- Every new route needs a login unless it is added to `PUBLIC_ROUTES` in `SecurityConfig`.
- There are no admin roles yet, so do not add admin routes before those exist.
- In production use HTTPS, leave out `COOKIE_SECURE`, and host the app and API on the same site
  (such as `example.in` and `api.example.in`), or browsers will not send the cookie.

## Consents
- `GET /me/consents` returns the current choice for `profile`, `emailAlerts` and `whatsappAlerts`.
- `PUT /me/consents` takes all three choices and the notice version the student was shown:
  `{"noticeVersion": "v1", "profile": true, "emailAlerts": true, "whatsappAlerts": false}`.
  `false` withdraws consent. Old rows are kept as history, and a new notice version is saved as a new consent.

## Profile
- `GET /me/profile` returns the profile and qualifications. Before the first save every field is `null` and
  `qualifications` is empty.
- `PUT /me/profile` takes the whole profile. The qualifications replace the saved ones:

```json
{
  "dob": "2001-02-03", "gender": "FEMALE", "category": "OBC_NCL", "stateCode": "JH", "district": "Ranchi",
  "pwbd": false, "exServiceman": false,
  "qualifications": [
    {"level": "10TH", "status": "COMPLETED"},
    {"level": "UG", "discipline": "Civil Engineering", "institution": "Ranchi University",
     "passingYear": 2023, "percentage": 71.25, "status": "COMPLETED"}
  ]
}
```

- In a qualification only `level` and `status` are required.
- The student must have given the `profile` consent (otherwise 403) and be 18 or older (otherwise 400).
- The first save changes the account from `ONBOARDING` to `ACTIVE`.

## Test
`.\mvnw.cmd test` (uses the in-memory database)

## Database changes
Add a new file in `src/main/resources/db/migration`, such as `V2__add_language_to_users.sql`.
Flyway runs it on the next start. Never edit a migration that has already run.
