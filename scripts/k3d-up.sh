#!/usr/bin/env bash
set -eu

CLUSTER_NAME="${K3D_CLUSTER_NAME:-loja-roupas-local}"
IMAGE_NAME="${LOJA_API_IMAGE:-loja-roupas-api:local}"
NAMESPACE="loja-roupas-local"

if [ ! -t 0 ]; then
  echo "Run this script from an interactive terminal." >&2
  exit 1
fi

secret_file=""
restore_terminal() {
  stty echo 2>/dev/null || true
  if [ -n "$secret_file" ]; then rm -f "$secret_file"; fi
}
trap restore_terminal EXIT
trap 'exit 1' HUP INT TERM

for command in k3d docker kubectl openssl; do
  if ! command -v "$command" >/dev/null 2>&1; then
    echo "Required command not found: $command" >&2
    exit 1
  fi
done

if ! k3d cluster list | awk 'NR > 1 {print $1}' | grep -Fxq "$CLUSTER_NAME"; then
  k3d cluster create "$CLUSTER_NAME" --agents 1 --wait
fi
kubectl config use-context "k3d-$CLUSTER_NAME"

printf "PostgreSQL user [loja_app]: "
read -r DB_USERNAME
DB_USERNAME="${DB_USERNAME:-loja_app}"
printf "Admin username [admin]: "
read -r APP_ADMIN_USERNAME
APP_ADMIN_USERNAME="${APP_ADMIN_USERNAME:-admin}"
printf "PostgreSQL password for this local cluster: "
stty -echo
read -r DB_PASSWORD
stty echo
printf '\n'
printf "Raw BCrypt hash for the local admin password (with or without {bcrypt} prefix): "
stty -echo
read -r APP_ADMIN_PASSWORD_HASH
stty echo
printf '\n'

if [ -z "$DB_PASSWORD" ] || [ -z "$APP_ADMIN_PASSWORD_HASH" ]; then
  echo "Database password and BCrypt hash are required." >&2
  exit 1
fi

case "$APP_ADMIN_PASSWORD_HASH" in
  \\{bcrypt\\}*) APP_ADMIN_PASSWORD_HASH="${APP_ADMIN_PASSWORD_HASH#\\{bcrypt\\}}" ;;
esac
case "$APP_ADMIN_PASSWORD_HASH" in
  '$2a"$(openssl rand -base64 48 | tr -d '\n')"
umask 077
secret_file="$(mktemp)"
{
  printf '%s\n' "POSTGRES_DB=sistema_loja_roupas"
  printf '%s\n' "POSTGRES_USER=$DB_USERNAME"
  printf '%s\n' "POSTGRES_PASSWORD=$DB_PASSWORD"
  printf '%s\n' "DB_USERNAME=$DB_USERNAME"
  printf '%s\n' "DB_PASSWORD=$DB_PASSWORD"
  printf '%s\n' "APP_ADMIN_USERNAME=$APP_ADMIN_USERNAME"
  printf '%s\n' "APP_ADMIN_PASSWORD_HASH=$APP_ADMIN_PASSWORD_HASH"
  printf '%s\n' "APP_JWT_SECRET=$APP_JWT_SECRET"
} > "$secret_file"

kubectl create namespace "$NAMESPACE" --dry-run=client -o yaml | kubectl apply -f -
kubectl create secret generic loja-roupas-api-secrets \
  --namespace "$NAMESPACE" \
  --from-env-file="$secret_file" \
  --dry-run=client -o yaml | kubectl apply -f -

docker build -t "$IMAGE_NAME" .
k3d image import "$IMAGE_NAME" --cluster "$CLUSTER_NAME"
kubectl apply -k k8s/overlays/k3d-dev
kubectl rollout status statefulset/postgres -n "$NAMESPACE" --timeout=240s
kubectl rollout status deployment/loja-roupas-api -n "$NAMESPACE" --timeout=240s

printf '\nAPI pronta. Em outro terminal execute:\n'
printf 'kubectl port-forward -n %s svc/loja-roupas-api 8080:8080\n' "$NAMESPACE"
*|'$2b"$(openssl rand -base64 48 | tr -d '\n')"
umask 077
secret_file="$(mktemp)"
{
  printf '%s\n' "POSTGRES_DB=sistema_loja_roupas"
  printf '%s\n' "POSTGRES_USER=$DB_USERNAME"
  printf '%s\n' "POSTGRES_PASSWORD=$DB_PASSWORD"
  printf '%s\n' "DB_USERNAME=$DB_USERNAME"
  printf '%s\n' "DB_PASSWORD=$DB_PASSWORD"
  printf '%s\n' "APP_ADMIN_USERNAME=$APP_ADMIN_USERNAME"
  printf '%s\n' "APP_ADMIN_PASSWORD_HASH=$APP_ADMIN_PASSWORD_HASH"
  printf '%s\n' "APP_JWT_SECRET=$APP_JWT_SECRET"
} > "$secret_file"

kubectl create namespace "$NAMESPACE" --dry-run=client -o yaml | kubectl apply -f -
kubectl create secret generic loja-roupas-api-secrets \
  --namespace "$NAMESPACE" \
  --from-env-file="$secret_file" \
  --dry-run=client -o yaml | kubectl apply -f -

docker build -t "$IMAGE_NAME" .
k3d image import "$IMAGE_NAME" --cluster "$CLUSTER_NAME"
kubectl apply -k k8s/overlays/k3d-dev
kubectl rollout status statefulset/postgres -n "$NAMESPACE" --timeout=240s
kubectl rollout status deployment/loja-roupas-api -n "$NAMESPACE" --timeout=240s

printf '\nAPI pronta. Em outro terminal execute:\n'
printf 'kubectl port-forward -n %s svc/loja-roupas-api 8080:8080\n' "$NAMESPACE"
*|'$2y"$(openssl rand -base64 48 | tr -d '\n')"
umask 077
secret_file="$(mktemp)"
{
  printf '%s\n' "POSTGRES_DB=sistema_loja_roupas"
  printf '%s\n' "POSTGRES_USER=$DB_USERNAME"
  printf '%s\n' "POSTGRES_PASSWORD=$DB_PASSWORD"
  printf '%s\n' "DB_USERNAME=$DB_USERNAME"
  printf '%s\n' "DB_PASSWORD=$DB_PASSWORD"
  printf '%s\n' "APP_ADMIN_USERNAME=$APP_ADMIN_USERNAME"
  printf '%s\n' "APP_ADMIN_PASSWORD_HASH=$APP_ADMIN_PASSWORD_HASH"
  printf '%s\n' "APP_JWT_SECRET=$APP_JWT_SECRET"
} > "$secret_file"

kubectl create namespace "$NAMESPACE" --dry-run=client -o yaml | kubectl apply -f -
kubectl create secret generic loja-roupas-api-secrets \
  --namespace "$NAMESPACE" \
  --from-env-file="$secret_file" \
  --dry-run=client -o yaml | kubectl apply -f -

docker build -t "$IMAGE_NAME" .
k3d image import "$IMAGE_NAME" --cluster "$CLUSTER_NAME"
kubectl apply -k k8s/overlays/k3d-dev
kubectl rollout status statefulset/postgres -n "$NAMESPACE" --timeout=240s
kubectl rollout status deployment/loja-roupas-api -n "$NAMESPACE" --timeout=240s

printf '\nAPI pronta. Em outro terminal execute:\n'
printf 'kubectl port-forward -n %s svc/loja-roupas-api 8080:8080\n' "$NAMESPACE"
*) ;;
  *)
    echo "Expected a BCrypt hash beginning with \\$2a\\$, \\$2b\\$ or \\$2y\\$." >&2
    exit 1
    ;;
esac
if [ "${#APP_ADMIN_PASSWORD_HASH}" -ne 60 ]; then
  echo "The BCrypt hash must contain exactly 60 characters." >&2
  exit 1
fi
APP_ADMIN_PASSWORD_HASH="{bcrypt}$APP_ADMIN_PASSWORD_HASH"

APP_JWT_SECRET="$(openssl rand -base64 48 | tr -d '\n')"
umask 077
secret_file="$(mktemp)"
{
  printf '%s\n' "POSTGRES_DB=sistema_loja_roupas"
  printf '%s\n' "POSTGRES_USER=$DB_USERNAME"
  printf '%s\n' "POSTGRES_PASSWORD=$DB_PASSWORD"
  printf '%s\n' "DB_USERNAME=$DB_USERNAME"
  printf '%s\n' "DB_PASSWORD=$DB_PASSWORD"
  printf '%s\n' "APP_ADMIN_USERNAME=$APP_ADMIN_USERNAME"
  printf '%s\n' "APP_ADMIN_PASSWORD_HASH=$APP_ADMIN_PASSWORD_HASH"
  printf '%s\n' "APP_JWT_SECRET=$APP_JWT_SECRET"
} > "$secret_file"

kubectl create namespace "$NAMESPACE" --dry-run=client -o yaml | kubectl apply -f -
kubectl create secret generic loja-roupas-api-secrets \
  --namespace "$NAMESPACE" \
  --from-env-file="$secret_file" \
  --dry-run=client -o yaml | kubectl apply -f -

docker build -t "$IMAGE_NAME" .
k3d image import "$IMAGE_NAME" --cluster "$CLUSTER_NAME"
kubectl apply -k k8s/overlays/k3d-dev
kubectl rollout status statefulset/postgres -n "$NAMESPACE" --timeout=240s
kubectl rollout status deployment/loja-roupas-api -n "$NAMESPACE" --timeout=240s

printf '\nAPI pronta. Em outro terminal execute:\n'
printf 'kubectl port-forward -n %s svc/loja-roupas-api 8080:8080\n' "$NAMESPACE"
