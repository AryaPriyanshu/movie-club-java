# Phase 5.6 production deployment

The included Compose stack runs PostgreSQL, the Spring backend, the standalone Next.js frontend, coturn, Prometheus, and Caddy HTTPS.

## 1. Server and DNS

Use a Linux server with Docker Engine and Docker Compose. Point these DNS records to the server's public IP:

- `APP_DOMAIN`, for example `movies.example.com`;
- `TURN_REALM`, for example `turn.movies.example.com`.

Open these inbound ports:

- TCP 80 and TCP/UDP 443 for HTTPS and HTTP/3;
- TCP/UDP 3478 for TURN;
- UDP 49160-49200 for TURN relays.

Do not expose PostgreSQL, backend port 8080, frontend port 3000, or Prometheus directly to the internet.

## 2. Production secrets

From the project root:

```bash
cp .env.production.example .env.production
openssl rand -base64 48
openssl rand -base64 48
openssl rand -base64 48
```

Use independent generated values for `POSTGRES_PASSWORD`, `MOVIECLUB_JWT_SECRET`, and `TURN_SHARED_SECRET`. Then set the real domain, public IP, TMDB token, and SMTP details. The SMTP sender must be verified with the provider.

Keep `.env.production` readable only by the deployment account and never add it to the ZIP or source control.

## 3. Validate and launch

```bash
docker compose --env-file .env.production -f docker-compose.production.yml config --quiet
docker compose --env-file .env.production -f docker-compose.production.yml up -d --build
docker compose --env-file .env.production -f docker-compose.production.yml ps
```

Caddy obtains and renews the public TLS certificate automatically after DNS and ports are correct.

Check application readiness and logs:

```bash
curl --fail https://movies.example.com/backend/actuator/health/readiness
docker compose --env-file .env.production -f docker-compose.production.yml logs --tail=200 backend caddy turn
```

Replace the example hostname in the readiness command.

## 4. Email verification

Production sets `MAIL_ENABLED=true` and disables console fallback. Test registration with an inbox you control and confirm the verification link uses the public HTTPS domain. Also test resend-verification and expired-link behavior.

## 5. Monitoring

Prometheus scrapes `/actuator/prometheus` every 15 seconds and includes alerts for backend downtime and a sustained server-error rate above 5%. Prometheus remains on the private Docker network. Connect an organization-approved Alertmanager or remote monitoring service before launch if alerts must page a person.

Caddy emits JSON access logs, and backend log entries include `requestId`; responses also carry `X-Request-ID`. Configure the host's container-log rotation and forward logs to the chosen retained log service.

## 6. Backups

Run database backups from a trusted host with PostgreSQL client tools installed. Example environment and command:

```bash
export POSTGRES_HOST=127.0.0.1
export POSTGRES_DB=movieclub
export POSTGRES_USER=movieclub
export POSTGRES_PASSWORD='the-production-database-password'
export BACKUP_DIR=/var/backups/movie-club
export BACKUP_RETENTION_DAYS=14
./deploy/backup-postgres.sh
```

Store encrypted copies off-server. Schedule the backup daily, monitor its exit code, and perform a restore drill into a disposable database before launch and at least quarterly:

```bash
RESTORE_CONFIRMED=YES ./deploy/restore-postgres.sh /var/backups/movie-club/movieclub-YYYYMMDDTHHMMSSZ.sql.gz
```

Uploads are stored in the `uploads_data` Docker volume and require a separate encrypted volume/filesystem backup.

## 7. Updating

Back up the database, replace the application directory with the reviewed release, validate Compose, and rebuild:

```bash
docker compose --env-file .env.production -f docker-compose.production.yml up -d --build
docker compose --env-file .env.production -f docker-compose.production.yml ps
```

Flyway applies forward-only migrations during backend startup. Never edit a migration that has already run in production.
