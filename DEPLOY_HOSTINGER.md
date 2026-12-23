# Deploy do MagaLift na VPS Hostinger (`srv2072247` — integrado ao `forja_caddy`)

O [docker-compose.prod.yml](docker-compose.prod.yml) foi adaptado para a infraestrutura já existente na sua VPS:
- **Reaproveita o `forja_caddy`** nas portas `80/443` via rede externa `forja-backend_forja_net`.
- **MySQL 8.4 isolado** na rede interna `magalift_net` (sem expor porta `3306` nem conflitar com `forja_mysql` ou `eventeset_mysql`).
- **Limites de memória enxutos** (`512m` MySQL com `innodb-buffer-pool-size=128M`, `512m` Backend com `-Xmx384m`, `256m` Frontend) para conviver com folga ao lado do Forja e do EventeSet.

---

## 1. Apontar o Subdomínio no DNS

No painel de DNS do seu domínio, crie um registro **Tipo A**:
- **Nome:** `magalift` (ex: `magalift.seudominio.com.br`)
- **Valor:** IP da VPS `srv2072247`

---

## 2. Enviar o Projeto para `/opt/magalift`

**Via Git (recomendado):**
```bash
git clone https://github.com/SEU_USUARIO/magalift.git /opt/magalift
```

**Ou direto do seu Windows (PowerShell):**
```powershell
scp -r C:\Users\Enzo\Downloads\MagaLift root@SEU_IP_DA_VPS:/opt/magalift
```

---

## 3. Configurar o `.env` na VPS

```bash
cd /opt/magalift
cp .env.prod.example .env
openssl rand -base64 48
nano .env
```

Preencha `CORS_ALLOWED_ORIGINS` (com `https://magalift.seudominio.com.br`), `DB_PASSWORD`, `MYSQL_ROOT_PASSWORD` e o `JWT_SECRET` gerado acima.

---

## 4. Subir os Containers do MagaLift

```bash
cd /opt/magalift
docker compose -f docker-compose.prod.yml up -d --build
docker compose -f docker-compose.prod.yml ps
```

---

## 5. Adicionar o MagaLift no `/opt/forja-backend/Caddyfile` e Recarregar (sem derrubar o Forja!)

1. Abra o Caddyfile existente:
   ```bash
   nano /opt/forja-backend/Caddyfile
   ```
2. Cole no final o conteúdo de `deploy/Caddyfile` (trocando `magalift.seudominio.com.br` pelo seu domínio real):
   ```caddy
   magalift.seudominio.com.br {
       encode gzip zstd

       handle /api/* {
           reverse_proxy magalift-backend:8080
       }

       handle /ws* {
           reverse_proxy magalift-backend:8080 {
               flush_interval -1
           }
       }

       handle /ws-native* {
           reverse_proxy magalift-backend:8080 {
               flush_interval -1
           }
       }

       handle {
           reverse_proxy magalift-frontend:3000
       }
   }
   ```
3. Valide e recarregue o Caddy **sem downtime**:
   ```bash
   docker exec forja_caddy caddy validate --config /etc/caddy/Caddyfile
   docker exec forja_caddy caddy reload --config /etc/caddy/Caddyfile
   ```

4. Teste no ar:
   ```bash
   curl https://magalift.seudominio.com.br/api/health
   ```
