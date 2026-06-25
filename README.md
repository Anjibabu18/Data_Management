# Data Management Backend

Spring Boot backend for the ADTMS application.

## Local setup

Set these environment variables before starting the app:

- `SPRING_DATASOURCE_URL`
- `SPRING_DATASOURCE_USERNAME`
- `SPRING_DATASOURCE_PASSWORD`
- `JWT_SECRET`

If they are not set, the app falls back to local defaults from `src/main/resources/application.properties`.

## Run locally

```bash
./mvnw spring-boot:run
```

## Docker

```bash
docker build -t adtms-backend .
docker run -p 8080:8080 -e SPRING_DATASOURCE_URL=... -e SPRING_DATASOURCE_USERNAME=... -e SPRING_DATASOURCE_PASSWORD=... -e JWT_SECRET=... adtms-backend
```

## Render deployment

1. Create a new Web Service from this repository, or import it using `render.yaml`.
2. Choose Docker as the runtime.
3. Add the required datasource and JWT environment variables in Render.
4. Enable auto-deploy so pushes to `main` redeploy automatically.

The GitHub Actions workflow also builds and pushes a Docker image to GHCR on `main` and can trigger a Render deploy hook if you add `RENDER_DEPLOY_HOOK_URL` as a secret.
