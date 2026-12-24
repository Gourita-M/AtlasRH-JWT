# AtlasRH: JWT Security and Jenkins Automation

AtlasRH is a Spring Boot REST API for human resources management. This repository is the starting point for the Sprint 3 / Brief 4 project: secure the API by role with JWT, and automate builds, tests, code analysis, Docker image creation, and publishing with Jenkins and SonarQube.

> **Sprint status:** verify the implementation before relying on this README as evidence of completion. The JWT/Docker/Jenkins files described below are sprint deliverables and may not all be present in the current checkout.

## Sprint brief

- **Duration:** 1 week (December 21–25, 2026)
- **Working mode:** team of 4
- **Deliverable:** secured project, working Jenkins pipeline, and presentation (Friday, December 25, 2026)

AtlasRH has already been tested and analyzed. Before pre-production, the technical management team requires:

1. API access protection according to user role.
2. Automatic code checks after every change.

The Java development team adds JWT authentication with three roles (`HR`, `MANAGER`, and `EMPLOYEE`) and configures a Jenkins pipeline that, on every push, compiles, tests, analyzes code quality with SonarQube, and builds the Docker image.

## Technical stack

- Java 17
- Maven
- Spring Boot / Spring MVC
- Spring Security
- JWT
- Liquibase
- PostgreSQL
- JUnit 5, Mockito, Spring MVC Test, and Spring Data JPA Test
- H2 for isolated tests
- JaCoCo
- Docker and Docker Compose
- Jenkins
- SonarQube

## Current project

The repository currently contains the AtlasRH REST API and its test suite. Related domains include departments, employees, contracts, leave types, leave requests, leave balances, and length-of-service calculations.

## Test strategy

- Service unit tests mock repositories and collaborators.
- Controller tests use `@WebMvcTest` and `MockMvc`.
- Repository tests use `@DataJpaTest`.
- End-to-end tests use `@SpringBootTest` and MockMvc across the web, service, repository, and database layers.

Tests use the `test` profile and an isolated in-memory H2 database (`jdbc:h2:mem:atlasrh-test`). Tests never connect to a development or deployment database.

Run the tests:

```bash
./mvnw test
```

Run one test class:

```bash
./mvnw test -Dtest=EmployeeServiceTest
```

Run all build and verification stages:

```bash
./mvnw clean verify
```

JaCoCo reports are generated under `target/site/jacoco/`, including `target/site/jacoco/index.html` and `target/site/jacoco/jacoco.xml`.

## Part 1: JWT security

### 1. Login

A login endpoint accepts an employee's email address and password and returns a JWT:

- The employee record stores its `HR`, `MANAGER`, or `EMPLOYEE` role and password.
- Passwords are hashed with BCrypt and must never be stored or logged in plain text.
- Passwords must not appear in plain text in the database or Liquibase changesets.
- The JWT has a limited validity period.
- The JWT signing secret comes from an environment variable and must be at least 32 characters.
- No secret may be committed to the repository.

### 2. Role-based API protection

| Role | Permitted access |
|---|---|
| `HR` | Departments, employees, and contracts (US1 to US3) |
| `MANAGER` | View and decide leave requests from their team (US4) |
| `EMPLOYEE` | Their own leave requests, leave balance, and seniority (US5 and US6) |

Security rules:

- No valid token: `401 Unauthorized`.
- Valid token with an incorrect role: `403 Forbidden`.
- A manager can view or decide only requests from their team; otherwise return `403`.
- An employee can access only their own requests; otherwise return `403`.
- User identity comes from the JWT, never from a request body. In particular, only the employee can cancel their own request.
- `401` and `403` responses must keep the API's existing JSON error format.
- Liquibase creates one demo account for each role with a hashed password.
- Swagger/OpenAPI provides a JWT `Authorize` action.
- Security tests cover `401`, `403`, and authorized access. Code coverage must remain above 80%.

An ownership or team check must be implemented on the server and must not rely on a client-supplied employee ID.

## Part 2: Docker

The application deliverable includes:

- A `Dockerfile`.
- A `.dockerignore`.
- A `docker-compose.yml` that starts the application and PostgreSQL with one command.
- An `.env.example` with variable names and safe/example values.
- Secrets passed through environment variables.
- A real `.env` file that is never committed.

Example expected environment variables:

| Variable | Purpose |
|---|---|
| `JWT_SECRET` | JWT signing secret, at least 32 characters |
| `JWT_EXPIRATION_MS` | JWT validity period in milliseconds |
| `POSTGRES_DB` | PostgreSQL database name |
| `POSTGRES_USER` | PostgreSQL application user |
| `POSTGRES_PASSWORD` | PostgreSQL application password |
| `SPRING_DATASOURCE_URL` | Application JDBC URL |
| `SPRING_DATASOURCE_USERNAME` | Application database username |
| `SPRING_DATASOURCE_PASSWORD` | Application database password |

Copy `.env.example` to `.env`, replace example values locally, and never commit `.env`:

```bash
cp .env.example .env
docker compose up --build
```

Stop and remove the containers:

```bash
docker compose down
```

The compose command should run only after the required Dockerfile and compose configuration have been added to the repository.

## Part 3: SonarQube

Run SonarQube in Docker with its own database. Analyze the project using the JaCoCo coverage report:

```bash
./mvnw clean verify
```

Then run the scanner against the SonarQube server with credentials supplied through the environment, for example:

```bash
SONAR_TOKEN=... ./mvnw sonar:sonar \
  -Dsonar.host.url=http://localhost:9000 \
  -Dsonar.projectKey=AtlasRH \
  -Dsonar.token=$SONAR_TOKEN \
  -Dsonar.qualitygate.wait=true
```

The Maven/CI scanner configuration must point to `target/site/jacoco/jacoco.xml`. The Quality Gate must pass; a red gate must fail the pipeline.

SonarQube and Jenkins credentials must remain outside source control.

## Part 4: Jenkins pipeline

Jenkins runs in Docker and the pipeline is defined in a root `Jenkinsfile`.

| Stage | Required behavior |
|---|---|
| 1. Build and tests | Run `mvn clean verify`; a failing test stops the pipeline |
| 2. Coverage | Retain and publish the JaCoCo report in Jenkins |
| 3. SonarQube analysis | Send source code and coverage to SonarQube |
| 4. Quality Gate | Stop the pipeline if the Quality Gate fails |
| 5. Docker image | Build the application image |
| 6. Publish | Push `latest` and the commit ID tags to Docker Hub only on `main` |

Pipeline requirements:

- Trigger on every push through polling or a webhook.
- Store the SonarQube token and Docker Hub access credentials in Jenkins Credentials.
- Never store the SonarQube token or Docker Hub access credential in the repository or Jenkinsfile.
- Docker Hub authentication uses a Docker Hub access token, not the account password.
- Publish only from `main`; tag both `latest` and the commit ID.

A Jenkins Docker setup and `Jenkinsfile` must be reviewed and committed as part of this sprint. Jenkins pipeline syntax and behavior should be validated against the team's Jenkins instance.

## Teamwork

- Divide work among 4 team members in Jira: tickets, acceptance criteria, and tasks.
- Update the Jira board every day.
- Create one branch per feature, for example:
  - `feature/jwt-security`
  - `feature/docker`
  - `feature/sonarqube`
  - `feature/jenkins`
- Merge features through a pull request reviewed by another team member.
- Every team member must be able to explain the complete project.
- Every team member must have commits and Jira tickets.

## How JWT and the pipeline work

### Authentication flow

1. The client submits employee credentials to the login endpoint.
2. Spring Security authenticates the BCrypt-hashed password.
3. AtlasRH issues a short-lived JWT containing the employee identity and role.
4. The client sends the token in `Authorization: Bearer <token>`.
5. Protected endpoints validate the token and authorize the role and resource ownership.
6. `401` and `403` responses use the existing API error format.

### CI/CD flow

1. A push triggers Jenkins.
2. Jenkins checks out the commit and runs Maven build and tests.
3. JaCoCo coverage is generated and retained.
4. Jenkins sends source and coverage to SonarQube.
5. The SonarQube Quality Gate determines whether the pipeline continues.
6. Jenkins builds the Docker application image.
7. For `main`, Jenkins publishes `latest` and commit-ID tags to Docker Hub using Jenkins Credentials.

## Bonus

- Trigger Jenkins using a GitHub webhook instead of regular polling.
- Add a refresh token.
- Display the SonarQube quality badge in this README.

## Deliverables

- GitHub repository containing the secured project, `Jenkinsfile`, and `docker-compose.yml`.
- Screenshot of a successful Jenkins pipeline.
- Screenshot of the SonarQube dashboard showing the passed Quality Gate and coverage.
- Postman collection covering login, `401`, `403`, and authorized access.
- This README with run instructions, environment variables, and explanations of JWT and the pipeline.
- Jira board.

## Environment and secrets

Never commit passwords, JWT secrets, SonarQube tokens, Docker Hub credentials, or real `.env` files.

Recommended local setup:

1. Copy `.env.example` to `.env` after `.env.example` exists.
2. Generate a JWT secret with at least 32 characters and keep it local.
3. Configure application profiles and datasource variables for the intended environment.
4. Configure SonarQube and Docker Hub credentials only in Jenkins Credentials or local environment variables.
5. Review Git status and secret scanning before commits.

## Success criteria

- Each role can access only permitted features.
- `401` and `403` responses are correct and preserve the API JSON format.
- No plain-text passwords or secrets exist in the repository.
- A push triggers the Jenkins pipeline without manual intervention.
- The SonarQube Quality Gate passes.
- Code coverage is above 80%.
- Every team member has commits and Jira tickets.

## Evaluation

- **10 minutes:** demonstration — log in, show role-based denied access, then push a change and trigger Jenkins through the SonarQube dashboard.
- **10 minutes:** explanation — security configuration, `Jenkinsfile`, and `docker-compose`.
- **15 minutes:** questions and answers.
- **10 minutes:** practical scenario.

## API documentation

When Swagger is running, open `/swagger-ui/index.html`. It must provide an `Authorize` button that accepts the JWT bearer token.

## Sprint 3 implementation status

### Starting and Docker

Copy `.env.example` to `.env`, replace placeholder values locally, and run:

```bash
docker compose up --build
```

The real `.env` is ignored and must not be committed. Compose starts PostgreSQL, the application, and SonarQube (with a dedicated PostgreSQL database).

Required variables:

- `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD`
- `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`
- `JWT_SECRET` (at least 32 characters)
- `JWT_EXPIRATION_MS`
- `REFRESH_TOKEN_EXPIRATION_MS`

### Authentication

`POST /api/auth/login` accepts employee email/password and returns an access token and opaque refresh token. Send the access token as `Authorization: Bearer <token>`. `POST /api/auth/refresh` rotates a refresh token: the stored old token is revoked and a new token pair is issued. `POST /api/auth/logout` revokes the supplied refresh token.

Refresh tokens are random opaque values; only SHA-256 hashes are stored in PostgreSQL in `refresh_tokens`. Raw refresh tokens are not logged or returned in database entities. Access/refresh lifetimes are environment-configurable.

Demo credentials are documented only for local demonstration: `hr@atlasrh.local`, `manager@atlasrh.local`, and `employee@atlasrh.local`; passwords are not reproduced in Liquibase (only BCrypt hashes are stored). Local demo passwords should be obtained from the team or changed after deployment. HR/legacy RH_MANAGER roles manage HR resources, MANAGERs manage their teams, and EMPLOYEEs access their own resources subject to server-side ownership checks.

### CI/CD

The root `Jenkinsfile` checks out, runs `mvn clean verify`, publishes JaCoCo, analyzes SonarQube, waits for the Quality Gate, builds Docker, and publishes `latest` plus commit-ID tags only for `main`. Configure Jenkins credential IDs `sonarqube-token` (secret text) and `dockerhub` (username/password or access token). Do not put credentials in source control.

### Verification status

The Maven/JaCoCo gate is intentionally not weakened. At the time of the current implementation pass, `mvn clean verify` failed the 80% line-coverage gate (reported 10%). Additional controller, security, refresh persistence, and ownership tests are required to reach it. Docker Compose configuration was validated with `.env.example`; a live PostgreSQL/application/Sonar startup was not available in this session.
