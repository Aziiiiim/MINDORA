# Deployment

Mindora runs on [Railway](https://railway.com) as two services in one project: the application,
built from the [`Dockerfile`](../Dockerfile), and a PostgreSQL database. Railway builds and deploys
every push to `main`.

The image holds the backend and the compiled web app (Spring Boot serves both, from the same origin).
The private content repository is cloned when the container starts ([`deploy/start.sh`](../deploy/start.sh)),
with a read-only token given at runtime, so that no secret ends up in the image.

## First setup

1. **Content token.** On GitHub, create a fine-grained personal access token with access to the
   `mindora-content` repository only, permission *Contents: read-only*.
2. **Project.** In Railway, create a project from the `MINDORA` GitHub repository. Railway finds the
   `Dockerfile` at the root and uses it.
3. **Database.** In the same project, add a PostgreSQL database (*New → Database → PostgreSQL*).
4. **Region.** In the settings of both services, choose the region closest to the learner
   (Southeast Asia, Singapore, for Hong Kong).
5. **Variables** of the application service (*Variables → Raw editor*). `Postgres` is the name of the
   database service: adapt the references if it is named differently.

   ```
   SPRING_DATASOURCE_URL=jdbc:postgresql://${{Postgres.PGHOST}}:${{Postgres.PGPORT}}/${{Postgres.PGDATABASE}}
   SPRING_DATASOURCE_USERNAME=${{Postgres.PGUSER}}
   SPRING_DATASOURCE_PASSWORD=${{Postgres.PGPASSWORD}}
   MINDORA_AUTH_PASSWORD=<the password that opens Mindora>
   MINDORA_TIME_ZONE=Asia/Hong_Kong
   CONTENT_REPOSITORY=Aziiiiim/mindora-content
   CONTENT_TOKEN=<the token from step 1>
   ```

   The database is reached over Railway's private network (`*.railway.internal`): no public
   connection is needed.
6. **Health check.** *Settings → Deploy → Healthcheck path*: `/api/session`. A deployment that does
   not answer stays offline and the previous one keeps running.
7. **Wait for CI.** *Settings → Source*: enable *Wait for CI*, so that a push is deployed only once
   the GitHub Actions checks pass.
8. **Address.** *Settings → Networking → Generate domain* gives an HTTPS address on `up.railway.app`.
9. **iPhone.** Open the address in Safari, enter the password, then *Share → Add to Home Screen*.

## Day to day

- **Code**: merge to `main`; Railway deploys once CI is green.
- **Content**: push to `mindora-content`, then *Restart* the application service in Railway: the
  content is fetched again at start-up and imported.
- **Password**: change `MINDORA_AUTH_PASSWORD`; every device has to enter the new one (ADR 0008).
- **Logs**: the application service's *Deployments → View logs*.

## Checking an image locally

```bash
docker build -t mindora .
docker run --rm -p 127.0.0.1:8080:8080 \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://host.docker.internal:5432/mindora \
  -e SPRING_DATASOURCE_USERNAME=mindora -e SPRING_DATASOURCE_PASSWORD=mindora \
  -e MINDORA_AUTH_PASSWORD=change-me \
  -v "$PWD/content-example:/app/content:ro" mindora
```
