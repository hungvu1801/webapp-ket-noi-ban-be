# Production deployment

This folder contains the HTTPS bootstrap for the matching demo. The production stack is defined in `docker-compose.prod.yml` at the repository root and publishes the app at `https://thienph.duckdns.org`.

Starting that Compose file brings up MySQL, Floci photo storage, the Spring Boot application, Nginx with TLS termination, Certbot renewal, and DuckDNS.

## Architecture

```
Internet
  |  :80   ACME HTTP-01 challenge, then redirect to HTTPS
  |  :443  TLS
  v
Nginx
  |-- /matching-photos/  --> Floci :4566
  |-- /ws                --> app :8080  (WebSocket)
  +-- /                  --> app :8080  (Spring Boot)

Certbot renews the certificate every 12 hours.
DuckDNS updates the public IP of thienph.duckdns.org.
```

The application container is reachable only on the Compose network. Host port `8080` is not published.

## Requirements

| Item | Notes |
|---|---|
| Docker Engine | Docker Compose v2 (`docker compose version`) |
| Public DNS | `thienph.duckdns.org` must resolve to this host |
| Firewall | TCP ports `80` and `443` open to the internet |
| DuckDNS account | Token from https://www.duckdns.org |
| Email | Used by Let's Encrypt for expiry notices. No account signup is required |

Run the commands below from the repository root.

## 1. Configure environment

```bash
cp .env.example .env
```

Edit `.env`:

```bash
DUCKDNS_TOKEN=your-duckdns-token
LETSENCRYPT_EMAIL=you@example.com
```

## 2. First-time certificate bootstrap

Nginx cannot start without certificate files, and Let's Encrypt must reach port 80. Run the bootstrap once:

```bash
bash infra/init-https.sh
```

The script:

1. Writes the TLS helper files used by Nginx
2. Starts Nginx with a temporary certificate
3. Requests a Let's Encrypt certificate for `thienph.duckdns.org`
4. Points the Nginx config at the issued certificate directory
5. Builds the application image and starts the full stack

When it finishes, open https://thienph.duckdns.org.

## 3. Start

After certificates exist, one command starts every service:

```bash
docker compose -f docker-compose.prod.yml up -d --build
```

Check status:

```bash
docker compose -f docker-compose.prod.yml ps
```

`mysql`, `floci`, and `app` should become healthy. `s3-init` exits after creating the `matching-photos` bucket; that is expected.

## 4. Verify

```bash
curl -I http://thienph.duckdns.org
curl -I https://thienph.duckdns.org
```

HTTP should redirect to HTTPS. HTTPS should return `200` or `302` to the login page, and the certificate issuer should be Let's Encrypt.

```bash
echo | openssl s_client -connect thienph.duckdns.org:443 -servername thienph.duckdns.org 2>/dev/null \
  | openssl x509 -noout -issuer -dates
```

### Operations

Check logs:

```bash
docker compose -f docker-compose.prod.yml logs -f app
docker compose -f docker-compose.prod.yml logs -f nginx
```

Rebuild the application after a code change:

```bash
docker compose -f docker-compose.prod.yml up -d --build app
```

Stop the stack without deleting data:

```bash
docker compose -f docker-compose.prod.yml stop
```

Remove containers and keep volumes:

```bash
docker compose -f docker-compose.prod.yml down
```

MySQL data and Floci objects live in the `mysql_data` and `floci-data` volumes.

## 5. Stop

### Stop the stack without deleting data:
```bash
docker compose -f docker-compose.prod.yml down
```

### Delete MySQL and Floci data:
```bash
docker compose -f docker-compose.prod.yml down -v
```

Run the bootstrap again:
```bash
bash infra/init-https.sh
```
