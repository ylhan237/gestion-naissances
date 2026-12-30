#!/usr/bin/env bash
# Ajoute la supervision au cluster kind. À lancer après deploy/kind/installer.sh, depuis la racine du dépôt.
set -euo pipefail
K="kubectl --context kind-naissances"
H="helm --kube-context kind-naissances"

$K create namespace supervision --dry-run=client -o yaml | $K apply -f - >/dev/null
$K -n supervision get secret grafana-admin >/dev/null 2>&1 || $K -n supervision create secret generic grafana-admin \
  --from-literal=utilisateur=admin --from-literal=mot-de-passe="$(openssl rand -hex 12)"
$K apply -f deploy/observabilite/courrier.yaml
$H upgrade --install sonde prometheus-blackbox-exporter --repo https://prometheus-community.github.io/helm-charts \
  --version 13.0.1 --namespace supervision -f deploy/observabilite/sonde.yaml
$H upgrade --install loki loki --repo https://grafana-community.github.io/helm-charts \
  --version 22.8.1 --namespace supervision -f deploy/observabilite/loki.yaml
$H upgrade --install alloy alloy --repo https://grafana.github.io/helm-charts \
  --version 1.17.0 --namespace supervision -f deploy/observabilite/alloy.yaml
$H upgrade --install supervision kube-prometheus-stack --repo https://prometheus-community.github.io/helm-charts \
  --version 96.13.1 --namespace supervision -f deploy/observabilite/prometheus.yaml --wait --timeout 15m
# Active les mesures, les alertes et le tableau de bord de l'application, sans changer sa version
$H upgrade naissances deploy/helm/naissances --namespace naissances --reset-then-reuse-values \
  --set observabilite.activer=true --wait --timeout 5m
