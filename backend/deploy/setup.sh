#!/usr/bin/env bash
# One-shot installer for the NexaMusic Listen Together server on an Oracle Cloud
# (or any Ubuntu 22.04/24.04) VM. Safe to re-run: it rebuilds and restarts.
#
#   sudo DOMAIN=jam.nexamusic.kushagrasingh.in bash deploy/setup.sh
#
# Run it from the backend/ directory of a checkout on the VM. The DNS A record
# for $DOMAIN must already point at this VM, or Caddy cannot get a certificate.
set -euo pipefail
export DEBIAN_FRONTEND=noninteractive

DOMAIN="${DOMAIN:?set DOMAIN, e.g. DOMAIN=jam.nexamusic.kushagrasingh.in}"
GO_VERSION="${GO_VERSION:-1.27.0}"
BACKEND_DIR="$(cd "$(dirname "$0")/.." && pwd)"

case "$(uname -m)" in
  aarch64) GOARCH=arm64 ;;   # Ampere A1 shape
  x86_64)  GOARCH=amd64 ;;   # E2.1.Micro shape
  *) echo "unsupported arch $(uname -m)"; exit 1 ;;
esac

echo "== packages"
if ! dpkg -s curl git gnupg iptables-persistent >/dev/null 2>&1; then
  apt-get update -y
  apt-get install -y curl git debian-keyring debian-archive-keyring apt-transport-https gnupg iptables-persistent
fi

echo "== Go $GO_VERSION"
if ! /usr/local/go/bin/go version 2>/dev/null | grep -q "go$GO_VERSION"; then
  curl -fsSL "https://go.dev/dl/go$GO_VERSION.linux-$GOARCH.tar.gz" -o /tmp/go.tgz
  rm -rf /usr/local/go && tar -C /usr/local -xzf /tmp/go.tgz && rm /tmp/go.tgz
fi

echo "== migrate previous service"
# Stop the previous units before moving their executable and state directory.
systemctl disable --now bitchord-jam.service 2>/dev/null || true
systemctl disable --now bitchord-keepalive.service 2>/dev/null || true
rm -f /etc/systemd/system/bitchord-jam.service /etc/systemd/system/bitchord-keepalive.service

# Rename the service account/group in place when upgrading an existing VM.
if id bitchord >/dev/null 2>&1 && ! id nexamusic >/dev/null 2>&1; then
  usermod --login nexamusic bitchord
  if getent group bitchord >/dev/null 2>&1 && ! getent group nexamusic >/dev/null 2>&1; then
    groupmod --new-name nexamusic bitchord
  fi
fi
id nexamusic >/dev/null 2>&1 || useradd --system --user-group --no-create-home --shell /usr/sbin/nologin nexamusic

# Preserve any existing server files while moving to the new directory name.
if [ -d /opt/bitchord-jam ]; then
  install -d /opt/nexamusic-jam
  cp -a /opt/bitchord-jam/. /opt/nexamusic-jam/
  rm -rf /opt/bitchord-jam
fi

echo "== build"
install -d -o nexamusic -g nexamusic /opt/nexamusic-jam
(cd "$BACKEND_DIR" && /usr/local/go/bin/go build -o /opt/nexamusic-jam/server .)
chown nexamusic:nexamusic /opt/nexamusic-jam/server

echo "== service"
install -m 644 "$BACKEND_DIR/deploy/nexamusic-jam.service" /etc/systemd/system/nexamusic-jam.service
install -m 644 "$BACKEND_DIR/deploy/nexamusic-keepalive.service" /etc/systemd/system/nexamusic-keepalive.service
systemctl daemon-reload
systemctl enable nexamusic-jam
systemctl restart nexamusic-jam
systemctl enable --now nexamusic-keepalive

echo "== caddy (HTTPS + WebSocket proxy)"
if ! command -v caddy >/dev/null; then
  curl -1sLf 'https://dl.cloudsmith.io/public/caddy/stable/gpg.key' | gpg --dearmor --yes -o /usr/share/keyrings/caddy-stable-archive-keyring.gpg
  curl -1sLf 'https://dl.cloudsmith.io/public/caddy/stable/debian.deb.txt' > /etc/apt/sources.list.d/caddy-stable.list
  apt-get update -y && apt-get install -y caddy
fi
sed "s/{\$DOMAIN}/$DOMAIN/" "$BACKEND_DIR/deploy/Caddyfile" > /tmp/Caddyfile
if ! cmp -s /tmp/Caddyfile /etc/caddy/Caddyfile; then
  mv /tmp/Caddyfile /etc/caddy/Caddyfile
  systemctl reload caddy || systemctl restart caddy
fi

echo "== deploy hook"
if [ -f /etc/bitchord-domain ] && [ ! -f /etc/nexamusic-domain ]; then
  mv /etc/bitchord-domain /etc/nexamusic-domain
fi
echo "$DOMAIN" > /etc/nexamusic-domain
install -m 755 "$BACKEND_DIR/deploy/nexamusic-deploy.sh" /usr/local/sbin/nexamusic-deploy
# Keep an alias for a pre-existing forced-command deploy key until its server-side
# authorized_keys entry is updated separately.
ln -sfn /usr/local/sbin/nexamusic-deploy /usr/local/sbin/bitchord-deploy

echo "== firewall"
# Oracle's Ubuntu images ship an iptables REJECT rule that blocks everything
# but SSH, independent of the VCN security list. Open 80/443 above it.
for port in 80 443; do
  while iptables -D INPUT -p tcp --dport "$port" -m state --state NEW -j ACCEPT 2>/dev/null; do :; done
  reject="$(iptables -L INPUT --line-numbers -n | awk '$2 == "REJECT" { print $1; exit }')"
  iptables -I INPUT "${reject:-1}" -p tcp --dport "$port" -m state --state NEW -j ACCEPT
done
netfilter-persistent save

echo "== check"
sleep 2
curl -fsS http://127.0.0.1:8000/healthz && echo
echo "Done. Once DNS resolves, https://$DOMAIN/healthz should answer."
