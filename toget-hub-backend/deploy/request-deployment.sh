#!/usr/bin/env bash
set -Eeuo pipefail

: "${DEPLOY_BUCKET:?DEPLOY_BUCKET is required}"
: "${EC2_INSTANCE_ID:?EC2_INSTANCE_ID is required}"
: "${GITHUB_SHA:?GITHUB_SHA is required}"

JAR_FILE="build/libs/toget-hub-backend-0.0.1-SNAPSHOT.jar"
export JAR_SHA256
JAR_SHA256="$(sha256sum "$JAR_FILE" | cut -d ' ' -f 1)"

WORK_DIR="$(mktemp -d)"
trap 'rm -rf -- "$WORK_DIR"' EXIT

aws s3 cp "$JAR_FILE" \
  "s3://$DEPLOY_BUCKET/backend/$GITHUB_SHA/app.jar" \
  --only-show-errors

aws s3 cp deploy/deploy.sh \
  "s3://$DEPLOY_BUCKET/backend/$GITHUB_SHA/deploy.sh" \
  --only-show-errors

# Build the SSM request without mixing JSON and shell escaping.
python3 - "$WORK_DIR/parameters.json" <<'PY'
import json
import os
import shlex
import sys

remote_script = '''
set -Eeuo pipefail
bucket="$1"
commit="$2"
checksum="$3"
script_file="$(mktemp)"
trap 'rm -f -- "$script_file"' EXIT

aws s3 cp \
  "s3://$bucket/backend/$commit/deploy.sh" \
  "$script_file" \
  --region ap-northeast-2 --only-show-errors

bash "$script_file" "$bucket" "$commit" "$checksum"
'''

command = shlex.join([
    "bash", "-c", remote_script, "--",
    os.environ["DEPLOY_BUCKET"],
    os.environ["GITHUB_SHA"],
    os.environ["JAR_SHA256"],
])

with open(sys.argv[1], "w") as file:
    json.dump({
        "commands": [command],
        "executionTimeout": ["600"],
    }, file)
PY

COMMAND_ID="$(aws ssm send-command \
  --instance-ids "$EC2_INSTANCE_ID" \
  --document-name AWS-RunShellScript \
  --parameters "file://$WORK_DIR/parameters.json" \
  --timeout-seconds 120 \
  --query 'Command.CommandId' \
  --output text)"

echo "Deployment command: $COMMAND_ID"

# SSM results may take a short time to become available.
for attempt in {1..90}; do
  if aws ssm get-command-invocation \
    --command-id "$COMMAND_ID" \
    --instance-id "$EC2_INSTANCE_ID" \
    --output json \
    > "$WORK_DIR/result.json" 2> "$WORK_DIR/error.txt"; then

    STATUS="$(python3 -c \
      'import json,sys; print(json.load(open(sys.argv[1]))["Status"])' \
      "$WORK_DIR/result.json")"

    case "$STATUS" in
      Success|Failed|Cancelled|TimedOut)
        python3 - "$WORK_DIR/result.json" <<'PY'
import json
import sys

with open(sys.argv[1]) as file:
    result = json.load(file)

print("Status:", result["Status"])
print(result.get("StandardOutputContent", ""))
print(result.get("StandardErrorContent", ""))
PY
        [[ "$STATUS" == "Success" ]]
        exit 0
        ;;
    esac
  else
    if ! grep -q 'InvocationDoesNotExist' "$WORK_DIR/error.txt"; then
      cat "$WORK_DIR/error.txt" >&2
      exit 1
    fi
  fi

  sleep 10
done

echo "Timed out waiting for deployment. Check SSM Run Command." >&2
exit 1