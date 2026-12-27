# Job Alert Server

Backend for the Government Job Alert Platform. Java 21, Spring Boot, MySQL 8.
The React frontend is in the `job-alert-client` repo.

## Run
1. Copy `.env.example` to `.env` and fill in `DB_PASSWORD` (your MySQL password),
   `GOOGLE_CLIENT_ID` and `JWT_SECRET`.
   The `job_alert` database is created on first start.
2. Run `.\mvnw.cmd spring-boot:run`

- API: http://localhost:4000
- Swagger UI: http://localhost:4000/swagger-ui.html (only if `.env` has `SWAGGER_ENABLED=true`; it is off by default)

To run without MySQL, on a temporary in-memory database:
`.\mvnw.cmd spring-boot:test-run "-Dspring-boot.run.profiles=test"`

## Code structure
Hexagonal architecture. Everything is under `com.jobalert.server`:

```text
domain                     core business concepts, plain Java
  model                    main objects: User, UserStatus, GoogleAccount, Consent, Profile, Qualification, Job, JobPost,
                           StudentJob, JobDetails, EligiblePost
  exception                business errors
  policy                   business rules: EligibilityPolicy, QualificationPolicy and FeePolicy
service                    what the app can do
  port/in                  interfaces for what the app offers: AuthUseCase, ConsentUseCase, ProfileUseCase,
                           StudentJobUseCase, AdminJobUseCase, AdminStudentUseCase,
                           AccountUseCase
  port/out                 interfaces for what the app needs: UserRepository, ConsentRepository, ProfileRepository,
                           JobRepository, StudentRepository, AdminRepository, AuditLogRepository, GoogleTokenPort
  command                  inputs to the use cases
  service                  the use cases: AuthServiceImpl, ConsentServiceImpl, ProfileServiceImpl,
                           StudentJobServiceImpl, AdminJobServiceImpl, AdminStudentServiceImpl,
                           AccountServiceImpl
adapter                    connects the app to the outside world
  in/web                   controllers, error handling, route security
    dto                    JSON shapes of requests and responses
    security               login session token and cookie, sign-in limit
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
- `POST /auth/google` takes `{"credential": "<Google ID token>", "adultConfirmed": true}`, creates or updates the user
  and sets an httpOnly `session` cookie. Without `adultConfirmed` a new user gets 403 and nothing is saved.
- `GET /auth/me` returns the user.
- `POST /auth/logout` signs the user out on all devices: it raises `users.session_version`, and a login made with an
  older number no longer works.
- Each internet address gets 20 sign-in tries a minute, then 429 (`SIGN_IN_TRIES_PER_MINUTE`). The counts are in memory,
  so this works only while one copy of the server runs. Behind Caddy or nginx set `FORWARD_HEADERS=native`.
- CSRF tokens are not used. The cookie is `SameSite=Lax`, and CORS refuses other sites.
- The user's `photoUrl` is their Google photo, updated at each sign-in. It is `null` if there is none.
- Every new route needs a login unless it is added to `PUBLIC_ROUTES` in `SecurityConfig`.
- Routes under `/admin` also need an admin. See Admin below.
- In production use HTTPS, leave out `COOKIE_SECURE`, and host the app and API on the same site
  (such as `example.in` and `api.example.in`), or browsers will not send the cookie.

## Letter on the home page
`GET /letter` needs no login: `{"message": "Keep going...", "shayari": ["line 1", "line 2"]}`.
Change the text with `LETTER_MESSAGE` and `LETTER_SHAYARI` (a `|` starts a new line), then restart.

## Consents
- `GET /me/consents` returns the current choice for `profile`, `emailAlerts` and `whatsappAlerts`.
- `PUT /me/consents` takes all three choices and the notice version the student was shown:
  `{"noticeVersion": "v1", "profile": true, "emailAlerts": true, "whatsappAlerts": false}`.
  `false` withdraws consent. Without the profile consent, the profile, qualifications and applied marks are deleted and
  the account goes back to `ONBOARDING`. The website always sends `false` for the two alerts for now. Old rows are kept as history, and a new notice version is saved as a new consent.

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
  If a student without a profile gives a date of birth under 18, the account is deleted.
- The first save changes the account from `ONBOARDING` to `ACTIVE`.

## My data
- `GET /me/data` returns everything stored about the student: account, profile, all consents and applied jobs.
- `DELETE /me` deletes the account with all of that, and returns 204. It cannot be undone.

## My jobs
`GET /me/jobs?view=todo&sort=last_date&page=0` returns one page of 20 jobs. All three parameters are optional,
and the values above are the defaults.

- `view=todo`: published jobs the student matches, has not applied for, and whose last date has not passed.
- `view=missed`: the same, but the last date has passed. It also includes closed jobs.
- `view=all`: the `todo` jobs, then the `applied` jobs. The My jobs table uses this.
- `view=applied`: jobs the student applied for, even if they no longer match. `eligiblePosts` can then be empty.
- `sort=last_date` puts the soonest last date first. `sort=salary` puts the highest `startingPay` first.
  Jobs without a last date or pay go last.
- `counts` has the size of all three lists, for the tabs.
- `todo` and `missed` are empty until the account is active and the `profile` consent is given.

```json
{
  "jobs": [
    {"id": 1, "organisation": "Sample Board", "advtNo": "01/2026", "title": "Support staff recruitment",
     "applyStart": "2026-01-01", "applyEnd": "2026-01-31", "examDate": null,
     "officialUrl": "https://example.com", "appliedAt": null,
     "startingPay": 19900,
     "eligiblePosts": [{"id": 11, "postName": "Clerk", "vacancies": 45, "salaryMin": 19900,
                        "salaryMax": 63200, "payLevel": "Level 2"}]}
  ],
  "page": 0, "size": 20, "totalJobs": 1, "totalPages": 1,
  "counts": {"todo": 1, "applied": 0, "missed": 0}
}
```

### Job details
`GET /me/jobs/{id}` returns one job in full, with why the student is eligible for each post (`checks`) and their fee.
It returns 404 if the job is a draft, or if the student neither matches it nor applied for it.

```json
{
  "id": 1, "organisation": "Sample Board", "advtNo": "01/2026", "title": "Support staff recruitment",
  "applyStart": "2026-01-01", "applyEnd": "2026-01-31", "examDate": null,
  "officialUrl": "https://example.com", "notificationPdfUrl": null,
  "documentsRequired": ["10th certificate", "Photo and signature"], "howToApply": ["Fill the form"],
  "appliedAt": null, "closed": false, "fee": 0,
  "eligiblePosts": [
    {"id": 11, "postName": "Clerk", "vacancies": 45, "salaryMin": 19900, "salaryMax": 63200, "payLevel": "Level 2",
     "checks": {
       "neededLevel": "12TH", "neededDiscipline": null, "neededPercentage": null,
       "yourLevel": "UG", "yourDiscipline": "Civil Engineering", "yourPercentage": 71.25,
       "minAge": 18, "maxAge": 27, "ageAsOn": "2026-01-01",
       "relaxationGroup": "OBC_NCL", "extraYears": 3, "yourAge": 24,
       "genderAllowed": "ANY", "yourGender": "FEMALE", "stateCode": null, "yourStateCode": "JH"}}
  ]
}
```

- `closed` is true when the last date has passed or an admin closed the job early.
- `documentsRequired` and `howToApply` are stored as text with one item on each line.
- `fee` is `0` when it is free and `null` when it is not stated for this student. The rules are in `FeePolicy`:
  a row for the student's category or gender wins over the `ANY` row, and the lower one counts if both exist.
  `job_fees` has no rows for PwBD or ex-servicemen, so a fee waiver for them is not shown.

### Mark as applied
`PUT /me/jobs/{id}/application` marks a job as applied and `DELETE` undoes it. Both return 204 with no body, and
doing either twice is fine. `PUT` returns 404 in the same cases as the job details, and it works after the last date.

### Matching rules
The matching rules are in `EligibilityPolicy`:
- With a maximum age of 27, the student must still be under 27 on the `age_as_on` date.
- A higher qualification counts for a lower one only if the post asks for no subject at that level.
- Minimum marks are not checked for now, because students are not asked for marks. The website shows the minimum instead.

## Admin
Set `ADMIN_EMAILS` in `.env` to the Google account emails that may use `/admin`, separated by commas, and restart.
Everyone else who signs in is a student and gets 403. On start the server adds a row to `admins` for each new email,
because jobs and audit logs point to it. Removing an email removes the access; the row stays.
`GET /auth/me` returns `adminRole`, which is `null` for students.

- `GET /admin/jobs?status=DRAFT&level=UG&page=0` lists all jobs, newest first, 20 a page. All parameters are optional.
  With a level, only the posts that a student with that level can apply for are shown.
- `POST /admin/jobs` creates a job as `DRAFT` or `PUBLISHED`. Students see a published job at once; no alert is sent.
  It returns 409 if the organisation already has a job with that `advtNo`.
- `GET /admin/jobs/1` returns one job with all its posts.
- `PUT /admin/jobs/1` takes the same JSON as `POST` and replaces the whole job. `status` can also be `CLOSED`.
  A published or closed job cannot become a draft again.
- `DELETE /admin/jobs/1` deletes the job and returns 204. It returns 409 if a student has applied for the job or was
  sent an alert about it. Close the job instead.
- `GET /admin/students?level=UG&stateCode=JH&category=SC&gender=FEMALE&page=0` lists students, newest first, 20 a page.
  `level` is the highest completed qualification. Students without an active profile consent are left out.
  Every view is recorded in `audit_logs`.

```json
{
  "organisation": "Sample Board", "advtNo": "01/2026", "title": "Support staff recruitment",
  "applyStart": "2026-01-01", "applyEnd": "2026-01-31", "examDate": null,
  "officialUrl": "https://example.com", "notificationPdfUrl": null,
  "documentsRequired": ["10th certificate", "Photo"], "howToApply": ["Fill the form"], "status": "DRAFT",
  "posts": [
    {"postName": "Clerk", "vacancies": 45, "minAge": 18, "maxAge": 27, "ageAsOn": "2026-01-01",
     "genderAllowed": "ANY", "stateCode": null, "salaryMin": 19900, "salaryMax": 63200, "payLevel": "Level 2",
     "qualifications": [{"level": "12TH", "discipline": null, "minPercentage": null}],
     "ageRelaxations": [{"appliesTo": "SC", "extraYears": 5}]}
  ],
  "fees": [{"category": "ANY", "gender": "ANY", "amount": 100}]
}
```

## Test
`.\mvnw.cmd test` (uses the in-memory database)

## Production
The files are in `deploy`, and the steps are in `DEPLOY.md` of the `job-alert-client` repo.
- `Caddyfile`, `job-alert.service` and `production.env.example`: web server, service and settings.
- `backup.sh` makes an encrypted backup and deletes backups older than 14 days. `restore.sh` puts one into an empty
  database.

## Database changes
Add a new file in `src/main/resources/db/migration`, such as `V4__add_language_to_users.sql`.
Flyway runs it on the next start. Never edit a migration that has already run.

## Free hosting: Render and TiDB Cloud
For a small start. The steps are in `DEPLOY.md` of the `job-alert-client` repo.
- `Dockerfile`: how Render builds and starts the backend.
- `deploy/render.env.example`: the settings to type into Render.
- TiDB ignores `CHECK` rules unless `tidb_enable_check_constraint` is on, so turn it on before the first start.
- TiDB's free plan keeps one daily backup for 1 day. `backup.sh` does not run on Render.
