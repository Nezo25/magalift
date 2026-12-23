# Deploy do MagaLift Backend na VPS Hostinger (`srv2072247`)

Arquitetura com repositórios separados:
- **Backend (este repositório):** Spring Boot 3.5 / Java 21 + MySQL 8.4 na VPS da Hostinger, exposto via HTTPS pelo `forja_caddy` (`forja-backend_forja_net`).
- **Frontend (repositório separado):** Next.js App Router hospedado na **Vercel**.

## Subir / Atualizar na VPS

```bash
cd /opt/magalift
git pull
docker compose -f docker-compose.prod.yml up -d --build
docker compose -f docker-compose.prod.yml ps
```

## Healthcheck HTTPS

```bash
curl -s https://magalift-api.179-198-111-19.sslip.io/api/health && echo ""
```
