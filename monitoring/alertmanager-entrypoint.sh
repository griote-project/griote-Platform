#!/bin/sh
set -eu

: "${MAIL_HOST:?MAIL_HOST must be set}"
: "${MAIL_PORT:?MAIL_PORT must be set}"
: "${MAIL_USER:?MAIL_USER must be set}"
: "${MAIL_PASSWORD:?MAIL_PASSWORD must be set}"
: "${EMAIL_FROM:?EMAIL_FROM must be set}"
: "${ALERT_EMAIL_TO:?ALERT_EMAIL_TO must be set}"

TEMPLATE="/etc/alertmanager/alertmanager.yml"
RUNTIME="/tmp/alertmanager.yml"

# Escape single quotes for YAML single-quoted scalars without regex substitution issues.
awk '
function yaml_sq(s) {
  gsub(/\047/, "\047\047", s)
  return "\047" s "\047"
}
{
  if ($0 ~ /^[[:space:]]*smtp_smarthost:/) {
    print "  smtp_smarthost: " yaml_sq(ENVIRON["MAIL_HOST"] ":" ENVIRON["MAIL_PORT"])
  } else if ($0 ~ /^[[:space:]]*smtp_from:/) {
    print "  smtp_from: " yaml_sq(ENVIRON["EMAIL_FROM"])
  } else if ($0 ~ /^[[:space:]]*smtp_auth_username:/) {
    print "  smtp_auth_username: " yaml_sq(ENVIRON["MAIL_USER"])
  } else if ($0 ~ /^[[:space:]]*smtp_auth_password:/) {
    print "  smtp_auth_password: " yaml_sq(ENVIRON["MAIL_PASSWORD"])
  } else if ($0 ~ /^[[:space:]]*- to:/) {
    print "      - to: " yaml_sq(ENVIRON["ALERT_EMAIL_TO"])
  } else {
    print $0
  }
}
' "$TEMPLATE" > "$RUNTIME"

chmod 600 "$RUNTIME"

exec /bin/alertmanager --config.file="$RUNTIME" "$@"
