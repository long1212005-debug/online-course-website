#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
umask 077
set -C
# Noclobber also protects a file created by another invocation.
{
  for key in MYSQL_ROOT_PASSWORD USER_DB_PASSWORD COURSE_DB_PASSWORD ENROLLMENT_DB_PASSWORD PAYMENT_DB_PASSWORD RABBIT_PASSWORD JWT_SECRET INTERNAL_SECRET; do
    value=$(openssl rand -hex 32)
    printf '%s=%s\n' "$key" "$value"
  done
  cat .env.example
} > .env
echo 'Đã tạo .env cho môi trường local.'
