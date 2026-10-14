#!/usr/bin/env bash
set -Eeuo pipefail

if [[ $# -ne 3 ]]; then
  echo "Usage: deploy.sh <bucket> <commit-sha> <jar-sha256>"
  exit 1
fi

BUCKET="$1"
COMMIT_SHA="$2"
JAR_SHA256="$3"
APP_DIR="/opt/toget-hub"
SERVICE="toget-hub"

[[ "$(id -u)" == "0" ]] || {
  echo "Run this script as root."
  exit 1
}

[[ "$COMMIT_SHA" =~ ^[a-f0-9]{40}$ ]]
[[ "$JAR_SHA256" =~ ^[a-f0-9]{64}$ ]]

# Prevent deployments from running at the same time.
exec 9>"$APP_DIR/.deploy.lock"
flock -n 9 || {
  echo "Another deployment is running."
  exit 1
}

WORK_DIR="$(mktemp -d "$APP_DIR/.deploy.XXXXXX")"
trap 'rm -rf -- "$WORK_DIR"' EXIT
DEPLOY_STARTED=0

health_check() {
  for attempt in {1..24}; do
    if systemctl is-active --quiet "$SERVICE" &&
       curl --fail --silent --show-error \
         --connect-timeout 2 --max-time 3 \
         http://127.0.0.1:8080/api/v1/health/db \
         > /dev/null 2>&1; then
      return 0
    fi
    sleep 5
  done
  return 1
}

rollback() {
  trap - ERR
  echo "Deployment failed."

  if [[ "$DEPLOY_STARTED" == "1" ]]; then
    echo "Restoring previous JAR."
    if systemctl stop "$SERVICE" &&
       install -o root -g root -m 644 \
         "$APP_DIR/app.jar.previous" "$APP_DIR/app.jar" &&
       systemctl start "$SERVICE" &&
       health_check; then
      echo "Previous version restored."
    else
      echo "Rollback failed. Check the service on EC2."
    fi
  fi

  exit 1
}

trap rollback ERR

# Download and verify before changing the running service.
aws s3 cp \
  "s3://$BUCKET/backend/$COMMIT_SHA/app.jar" \
  "$WORK_DIR/app.jar" \
  --region ap-northeast-2 --only-show-errors

printf '%s  %s\n' "$JAR_SHA256" "$WORK_DIR/app.jar" |
  sha256sum --check --status

# Keep one previous version for rollback.
install -o root -g root -m 644 \
  "$APP_DIR/app.jar" "$APP_DIR/app.jar.previous"

chown root:root "$WORK_DIR/app.jar"
chmod 644 "$WORK_DIR/app.jar"

DEPLOY_STARTED=1
systemctl stop "$SERVICE"
mv "$WORK_DIR/app.jar" "$APP_DIR/app.jar"
systemctl start "$SERVICE"

health_check
trap - ERR

echo "Deployment successful: $COMMIT_SHA"