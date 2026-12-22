#!/bin/sh
set -eu
umask 077
printf '%s' "$MAIL_PASSWORD" > /tmp/mail-password
cat > /tmp/alertmanager.yml <<CONFIG
route:
  receiver: owner
  group_wait: 30s
  repeat_interval: 12h
receivers:
  - name: owner
    email_configs:
      - to: '$ALERT_EMAIL'
        from: '$MAIL_FROM'
        smarthost: '$MAIL_HOST:$MAIL_PORT'
        auth_username: '$MAIL_USERNAME'
        auth_password_file: /tmp/mail-password
        send_resolved: true
CONFIG
exec /bin/alertmanager --config.file=/tmp/alertmanager.yml --storage.path=/alertmanager
