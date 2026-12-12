#!/usr/bin/env bash
# Self-strip Windows CRLF line endings and re-execute with a clean LF file.
# If the auto-strip fails (locked filesystem), run manually:
#   sed -i 's/\r//' infra/init-https.sh && bash infra/init-https.sh
grep -qF $'\r' "$0" 2>/dev/null && tr -d '\r' < "$0" > "${0}.lf" && mv "${0}.lf" "$0" && exec bash "$0" "$@"

set -euo pipefail

# ---------------------------------------------------------------------------
# infra/init-https.sh
# One-time script to obtain a Let's Encrypt SSL certificate for
# thienph.duckdns.org via the HTTP-01 challenge (certbot webroot).
#
# Run from the project root:
#   bash infra/init-https.sh
#
# LETSENCRYPT_EMAIL is read from the environment, or from .env when unset.
# ---------------------------------------------------------------------------

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
cd "$ROOT_DIR"

DOMAIN="thienph.duckdns.org"
DATA_PATH="./certbot"
COMPOSE_FILE="docker-compose.prod.yml"
NGINX_CONF="nginx/conf.d/app.conf"
RSA_KEY_SIZE=4096

RED='\033[0;31m'; GREEN='\033[0;32m'; YELLOW='\033[1;33m'; NC='\033[0m'
info()  { echo -e "${GREEN}[INFO]${NC}  $*"; }
warn()  { echo -e "${YELLOW}[WARN]${NC}  $*"; }
error() { echo -e "${RED}[ERROR]${NC} $*" >&2; }

# Load .env so LETSENCRYPT_EMAIL and DUCKDNS_TOKEN can live in one file.
if [ -f .env ]; then
    set -a
    # shellcheck disable=SC1091
    . ./.env
    set +a
fi

# ---------------------------------------------------------------------------
# Validate email
# ---------------------------------------------------------------------------
EMAIL="${LETSENCRYPT_EMAIL:-}"
if [[ -z "$EMAIL" || "$EMAIL" == "you@example.com" ]]; then
    error "LETSENCRYPT_EMAIL is not set."
    echo  "  Set it in .env, or:"
    echo  "  export LETSENCRYPT_EMAIL=your@email.com"
    echo  "  Then run this script again."
    exit 1
fi

if [[ -z "${DUCKDNS_TOKEN:-}" || "${DUCKDNS_TOKEN}" == "xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx" ]]; then
    error "DUCKDNS_TOKEN is not set. Copy .env.example to .env and fill in the token."
    exit 1
fi

# ---------------------------------------------------------------------------
# Check for existing certificate artifacts
# ---------------------------------------------------------------------------
if docker compose -f "$COMPOSE_FILE" run --rm --no-deps --entrypoint bash certbot \
    -c "ls /etc/letsencrypt/live/ 2>/dev/null | grep -q '^${DOMAIN}'" 2>/dev/null; then
    warn "Certificate artifacts already exist for $DOMAIN."
    read -rp "    Re-issue from scratch? This will request a new certificate. [y/N] " decision
    [[ "$decision" =~ ^[Yy]$ ]] || { echo "Aborted."; exit 0; }
fi

# ---------------------------------------------------------------------------
# Create required directories
# ---------------------------------------------------------------------------
info "Creating directories: $DATA_PATH/conf and $DATA_PATH/www ..."
mkdir -p "$DATA_PATH/conf" "$DATA_PATH/www"

# ---------------------------------------------------------------------------
# Write TLS session parameters directly (no external URL -- avoids 404 errors)
# ---------------------------------------------------------------------------
if [ ! -e "$DATA_PATH/conf/options-ssl-nginx.conf" ]; then
    info "Writing TLS session parameters ..."
    cat > "$DATA_PATH/conf/options-ssl-nginx.conf" << 'SSLEOF'
ssl_session_cache shared:le_nginx_SSL:10m;
ssl_session_timeout 1440m;
ssl_session_tickets off;
ssl_protocols TLSv1.2 TLSv1.3;
ssl_prefer_server_ciphers off;
ssl_ciphers "ECDHE-ECDSA-AES128-GCM-SHA256:ECDHE-RSA-AES128-GCM-SHA256:ECDHE-ECDSA-AES256-GCM-SHA384:ECDHE-RSA-AES256-GCM-SHA384:ECDHE-ECDSA-CHACHA20-POLY1305:ECDHE-RSA-CHACHA20-POLY1305:DHE-RSA-AES128-GCM-SHA256:DHE-RSA-AES256-GCM-SHA384";
SSLEOF
fi

# ---------------------------------------------------------------------------
# Generate DH parameters using the certbot container's openssl (no download)
# ---------------------------------------------------------------------------
if [ ! -e "$DATA_PATH/conf/ssl-dhparams.pem" ]; then
    info "Generating DH parameters -- this may take ~30 seconds ..."
    docker compose -f "$COMPOSE_FILE" run --rm --no-deps --entrypoint \
        "openssl dhparam -out /etc/letsencrypt/ssl-dhparams.pem 2048" \
        certbot
fi

# ---------------------------------------------------------------------------
# Normalise nginx config to use the canonical cert path ($DOMAIN, not -0001).
# ---------------------------------------------------------------------------
info "Setting certificate path in $NGINX_CONF to: $DOMAIN ..."
sed -i "s|/live/[^/]*/fullchain\.pem|/live/${DOMAIN}/fullchain.pem|g" "$NGINX_CONF"
sed -i "s|/live/[^/]*/privkey\.pem|/live/${DOMAIN}/privkey.pem|g"     "$NGINX_CONF"

# ---------------------------------------------------------------------------
# Create a temporary self-signed certificate so nginx can start.
# nginx refuses to start if the ssl_certificate file does not exist.
# ---------------------------------------------------------------------------
info "Creating a temporary self-signed certificate ..."
mkdir -p "$DATA_PATH/conf/live/$DOMAIN"
docker compose -f "$COMPOSE_FILE" run --rm --no-deps --entrypoint \
    "openssl req -x509 -nodes -newkey rsa:$RSA_KEY_SIZE -days 1 \
     -keyout /etc/letsencrypt/live/$DOMAIN/privkey.pem \
     -out    /etc/letsencrypt/live/$DOMAIN/fullchain.pem \
     -subj   /CN=localhost" \
    certbot

# ---------------------------------------------------------------------------
# Start nginx with the temporary certificate.
# --no-deps keeps the bootstrap independent of the application container,
# which is not required for the ACME HTTP-01 challenge.
# ---------------------------------------------------------------------------
info "Starting nginx with temporary certificate ..."
docker compose -f "$COMPOSE_FILE" up --force-recreate --no-deps -d nginx
echo "Waiting 5 seconds for nginx to become ready ..."
sleep 5

# ---------------------------------------------------------------------------
# Remove ALL existing certificate artifacts for this domain so that certbot
# creates the final cert under the canonical name (not $DOMAIN-0001).
# ---------------------------------------------------------------------------
info "Removing stale certificate artifacts for $DOMAIN ..."
docker compose -f "$COMPOSE_FILE" run --rm --no-deps --entrypoint bash certbot \
    -c "rm -rf \
        /etc/letsencrypt/live/${DOMAIN} \
        /etc/letsencrypt/live/${DOMAIN}-* \
        /etc/letsencrypt/archive/${DOMAIN} \
        /etc/letsencrypt/archive/${DOMAIN}-* \
        /etc/letsencrypt/renewal/${DOMAIN}.conf \
        /etc/letsencrypt/renewal/${DOMAIN}-*.conf \
        2>/dev/null; true"

# ---------------------------------------------------------------------------
# Request the real Let's Encrypt certificate.
# --cert-name forces the live directory to /etc/letsencrypt/live/$DOMAIN/.
# ---------------------------------------------------------------------------
info "Requesting Let's Encrypt certificate for $DOMAIN (email: $EMAIL) ..."
docker compose -f "$COMPOSE_FILE" run --rm --no-deps --entrypoint bash certbot \
    -c "certbot certonly --webroot -w /var/www/certbot \
        --cert-name ${DOMAIN} \
        --email ${EMAIL} \
        --agree-tos --no-eff-email \
        -d ${DOMAIN}"

# ---------------------------------------------------------------------------
# Confirm the certificate path; fall back if certbot still used another name.
# ---------------------------------------------------------------------------
info "Locating the issued certificate ..."
CERT_NAME=$(docker compose -f "$COMPOSE_FILE" run --rm --no-deps --entrypoint bash certbot \
    -c "ls /etc/letsencrypt/live/ | grep '^${DOMAIN}'" \
    2>/dev/null | tr -d '\r' | grep "^${DOMAIN}" | sort -V | tail -1)

if [ -z "$CERT_NAME" ]; then
    error "Could not find certificate directory for $DOMAIN after issuance."
    exit 1
fi

info "Certificate stored as: $CERT_NAME"

if [ "$CERT_NAME" != "$DOMAIN" ]; then
    warn "certbot used name '$CERT_NAME' -- updating $NGINX_CONF ..."
    sed -i "s|/live/[^/]*/fullchain\.pem|/live/${CERT_NAME}/fullchain.pem|g" "$NGINX_CONF"
    sed -i "s|/live/[^/]*/privkey\.pem|/live/${CERT_NAME}/privkey.pem|g"     "$NGINX_CONF"
fi

# ---------------------------------------------------------------------------
# Build and start the full production stack
# ---------------------------------------------------------------------------
info "Building and starting the full production stack ..."
docker compose -f "$COMPOSE_FILE" up -d --build

info "Reloading nginx with the Let's Encrypt certificate ..."
docker compose -f "$COMPOSE_FILE" exec nginx nginx -t
docker compose -f "$COMPOSE_FILE" exec nginx nginx -s reload

# ---------------------------------------------------------------------------
# Summary
# ---------------------------------------------------------------------------
echo ""
echo -e "${GREEN}============================================================${NC}"
echo -e "${GREEN}  SSL certificate successfully issued for $DOMAIN${NC}"
echo -e "${GREEN}============================================================${NC}"
echo ""
echo "The production stack is running."
echo "Open https://$DOMAIN"
echo ""
echo "Later starts only need:"
echo "  docker compose -f $COMPOSE_FILE up -d --build"
echo ""
warn "Ports 80 (HTTP) and 443 (HTTPS) must be reachable from the internet."
warn "The certificate renews automatically every 12 hours while certbot is running."
echo ""
