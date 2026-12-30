#!/usr/bin/env bash
# Installe tout sur le cluster kind, à partir du code local. Peut être relancé sans risque.
# Prérequis : docker, kind, kubectl, helm, openssl. À lancer depuis la racine du dépôt.
# INSTANCES_BASE=1 économise de la mémoire sur un petit PC, mais sans copie de secours de la base.
set -euo pipefail

K="kubectl --context kind-naissances"
H="helm --kube-context kind-naissances"
NS=naissances

echo "== Composants du cluster"
$K apply --server-side -f https://github.com/kubernetes-sigs/gateway-api/releases/download/v1.7.0/standard-install.yaml >/dev/null
$H upgrade --install ngf oci://ghcr.io/nginx/charts/nginx-gateway-fabric --version 2.9.2 \
  --namespace nginx-gateway --create-namespace \
  --set nginx.service.type=NodePort --set nginx.service.externalTrafficPolicy=Cluster \
  --set 'nginx.service.nodePorts[0].port=30443' --set 'nginx.service.nodePorts[0].listenerPort=443' >/dev/null
$H upgrade --install cert-manager oci://quay.io/jetstack/charts/cert-manager --version v1.22.0 \
  --namespace cert-manager --create-namespace --set crds.enabled=true >/dev/null
$H upgrade --install cnpg cloudnative-pg --repo https://cloudnative-pg.github.io/charts --version 0.30.0 \
  --namespace cnpg-system --create-namespace >/dev/null
for d in nginx-gateway cert-manager cnpg-system; do
  $K wait --namespace "$d" --for=condition=Available deployment --all --timeout=600s
done

echo "== Secrets, créés au hasard une seule fois"
$K create namespace $NS --dry-run=client -o yaml | $K apply -f - >/dev/null
# Refuse tout pod qui demande des droits inutiles
$K label namespace $NS pod-security.kubernetes.io/enforce=restricted --overwrite >/dev/null
$K -n $NS get secret naissances-admin >/dev/null 2>&1 || $K -n $NS create secret generic naissances-admin \
  --from-literal=email=admin@ndoumba.test --from-literal=mot-de-passe="$(openssl rand -hex 12)"
$K -n $NS get secret naissances-s3 >/dev/null 2>&1 || $K -n $NS create secret generic naissances-s3 \
  --from-literal=cle="$(openssl rand -hex 10)" --from-literal=secret="$(openssl rand -hex 24)"

echo "== Images du code local"
VERSION="local-$(date +%Y%m%d%H%M%S)"
for i in api:backend site:frontend; do
  docker build -q --provenance=false -t "naissances-${i%%:*}:$VERSION" "${i##*:}"
  kind load docker-image "naissances-${i%%:*}:$VERSION" --name naissances
done

echo "== Application"
$H upgrade --install naissances deploy/helm/naissances --namespace $NS \
  --set images.api=naissances-api --set images.site=naissances-site --set images.version="$VERSION" --set base.instances="${INSTANCES_BASE:-2}" \
  --rollback-on-failure --timeout 10m
echo "Site : https://localhost:8443 (certificat local, avertissement normal)"
