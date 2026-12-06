# Kubernetes

Os arquivos em `k8s/base/` fornecem uma base para execução no Kubernetes. Eles não criam recursos nem publicam imagens por conta própria.

## Antes de aplicar

1. Publique a imagem com digest OCI ou tag imutável vinculada ao SHA do commit. Substitua o marcador em `deployment.yaml` pela referência exata publicada; não use `:latest`.
2. Ajuste `DB_URL` em `configmap.yaml` para o endpoint real do PostgreSQL.
3. Configure `APP_ADMIN_PASSWORD_HASH` com um hash BCrypt aceito pela aplicação. Nunca use senha em texto puro. Gere um JWT aleatório com pelo menos 32 bytes; por exemplo, `openssl rand -base64 48` gera 48 bytes aleatórios antes da codificação.
4. Crie o Secret sem colocar valores sensíveis na linha de comando ou no histórico do shell. Em um terminal Bash confiável, execute o bloco abaixo, informe os valores nos prompts e mantenha o arquivo temporário protegido:

```sh
set -euo pipefail
umask 077
secret_file="$(mktemp)"
trap 'rm -f "$secret_file"' EXIT

read -r -p "DB_USERNAME: " DB_USERNAME
read -r -s -p "DB_PASSWORD: " DB_PASSWORD; printf '\n'
read -r -p "APP_ADMIN_USERNAME: " APP_ADMIN_USERNAME
read -r -s -p "APP_ADMIN_PASSWORD_HASH (BCrypt): " APP_ADMIN_PASSWORD_HASH; printf '\n'
APP_JWT_SECRET="$(openssl rand -base64 48)"

printf '%s\n' \
  "DB_USERNAME=$DB_USERNAME" \
  "DB_PASSWORD=$DB_PASSWORD" \
  "APP_ADMIN_USERNAME=$APP_ADMIN_USERNAME" \
  "APP_ADMIN_PASSWORD_HASH=$APP_ADMIN_PASSWORD_HASH" \
  "APP_JWT_SECRET=$APP_JWT_SECRET" > "$secret_file"

kubectl create secret generic loja-roupas-api-secrets \
  --from-env-file="$secret_file" \
  --dry-run=client -o yaml | kubectl apply -f -
```

O arquivo temporário é removido ao terminar. Execute em uma estação confiável, não habilite tracing de shell (`set -x`) e confirme que o Secret Manager/Kubernetes do cluster atende à política de armazenamento e criptografia da organização. Não registre os valores em tickets ou logs.

5. Confirme que o cluster possui uma StorageClass padrão capaz de provisionar um volume `ReadWriteOnce`. O Deployment usa uma réplica para manter o volume de uploads local consistente; aumente réplicas somente após migrar os uploads para armazenamento compartilhado e revisar a estratégia de sessão.
6. Renderize e revise os manifests antes de aplicar:

```sh
kubectl kustomize k8s/base
kubectl diff -k k8s/base
```

A aplicação real deve ocorrer somente após aprovação operacional:

```sh
kubectl apply -k k8s/base
kubectl rollout status deployment/loja-roupas-api
```

O Deployment usa probes TCP na porta 8080. Ajuste requests/limits e réplicas conforme carga e recursos do cluster. Configure NetworkPolicy, TLS/Ingress, backup do banco, armazenamento persistente de uploads e política de atualização antes de produção.

A compatibilidade com OpenShift ainda precisa ser validada no cluster de destino, especialmente UID arbitrário, SCC e permissões do volume. A renderização Kustomize no CI não substitui essa validação.
