# dbLens

dbLens is a counterparty intelligence application for relationship managers and operations teams. It combines dashboards, risk and watchlist views, counterparty details, meeting workflows, simulations, and an AI copilot to help users assess counterparties and prepare relationship-management activities. The Angular frontend communicates with a Spring Boot backend, with an optional AI layer that can run in mock, Gemini, or Vertex AI mode.

## Repository layout

- `frontend/` - Angular application.
- `backend/` - Spring Boot API and application UI host.
- `Dockerfile` - production multi-stage build for the Angular and Spring Boot application.
- `terraform/` - optional infrastructure definitions.
- `openshift-api/` - optional separate Python API example.

## Prerequisites

- Java 25
- Maven 3.9 or compatible
- Node.js 20 and npm
- Docker, if running through the container build

## Local development

Run the backend and frontend in separate terminals from the repository root.

### 1. Start the backend

The default AI provider is `mock`, so the backend can start without cloud credentials:

```sh
cd backend
mvn spring-boot:run
```

The backend starts on `http://localhost:8080` by default.

Useful backend endpoints:

- Application: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI document: `http://localhost:8080/v3/api-docs`

### 2. Start the frontend

```sh
cd frontend
npm install
npm start
```

Angular's development server is typically available at `http://localhost:4200`. The development environment is configured to call `http://localhost:8080`.

## AI configuration

The backend supports three `AI_PROVIDER` values:

- `mock` - default, fully local/non-cloud behavior.
- `vertex` - Google Vertex AI using Application Default Credentials.
- `gemini` - legacy Gemini API-key integration.

### Vertex AI

Configure Application Default Credentials and set:

```sh
AI_PROVIDER=vertex
GOOGLE_CLOUD_PROJECT=your-project-id
GOOGLE_CLOUD_LOCATION=asia-south2
VERTEX_MODEL=gemini-2.5-flash
VERTEX_WEB_SEARCH=true
```

Run the backend from `backend/` after exporting these variables for the current shell.

### Gemini API-key mode

```sh
AI_PROVIDER=gemini
GEMINI_API_KEY=your-api-key
GEMINI_MODEL=gemini-2.5-flash
GEMINI_WEB_SEARCH=true
```

Do not commit credentials or API keys to the repository.

## Docker

Build and run the combined application image:

```sh
docker build -t dblens .
docker run --rm -p 8080:8080 dblens
```

Open `http://localhost:8080`. The image builds the Angular frontend and bundles it into the Spring Boot application.

The container's HTTP port can be changed with `PORT`; for example:

```sh
docker run --rm -p 9090:9090 -e PORT=9090 dblens
```

## Build and test

Backend:

```sh
cd backend
mvn test
mvn package
```

Frontend:

```sh
cd frontend
npm test
npm run build
```

Angular test execution may require a compatible browser available in the development environment.
