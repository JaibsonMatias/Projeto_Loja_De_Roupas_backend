# Kubernetes

Os arquivos em `k8s/base/` fornecem uma base para execução no Kubernetes. Eles não criam recursos nem publicam imagens por conta própria.

## Antes de aplicar

1. Publique a imagem com uma tag imutável baseada no SHA do commit ou use um digest OCI. Substitua o marcador em `deployment.yaml` pela referência exata da imagem publicada; evite `:latest`.
2. Ajuste `DB_URL` em `configmap.yaml` para o endpoint real do PostgreSQL.
3. Gere previamente um hash compatível com o mecanismo de autenticação da aplicação para `APP_ADMIN_PASSWORD_HASH`. Não use a senha em texto puro.
4. Crie o Secret no namespace de destino sem versionar seus valores:

```sh
kubectl create secret generic loja-roupas-api-secrets \
  --from-literal=DB_USERNAME='<usuario>' \
  --from-literal=DB_PASSWORD='<senha-do-banco>' \
  --from-literal=APP_ADMIN_USERNAME='<usuario-admin>' \
  --from-literal=APP_ADMIN_PASSWORD_HASH='<hash-da-senha-admin>' \
  --from-literal=APP_JWT_SECRET='<segredo-forte>' \
  --dry-run=client -o yaml | kubectl apply -f -
```

5. Confirme que o cluster possui uma StorageClass padrão capaz de provisionar um volume `ReadWriteOnce`. O Deployment usa uma réplica para manter o volume de uploads local consistente; aumente réplicas somente após migrar os uploads para armazenamento compartilhado (por exemplo, objeto S3 compatível) e revisar a estratégia de sessão.

6. Valide e aplique:

```sh
kubectl kustomize k8s/base
kubectl apply -k k8s/base
kubectl rollout status deployment/loja-roupas-api
```

O Deployment usa probes TCP na porta 8080 para não depender de endpoints de health específicos. Ajuste requests/limits e réplicas conforme carga e recursos do cluster. Configure NetworkPolicy, TLS/Ingress, backup do banco, armazenamento persistente de uploads e política de atualização antes de produção.
