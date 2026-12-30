{{/* Étiquettes communes. Usage : include "etiquettes" "api" */}}
{{- define "etiquettes" -}}
app.kubernetes.io/name: {{ . }}
app.kubernetes.io/part-of: naissances
{{- end }}

{{/* Réglages de sécurité d'un conteneur : aucun droit système, disque en lecture seule */}}
{{- define "conteneur-durci" -}}
allowPrivilegeEscalation: false
readOnlyRootFilesystem: true
capabilities: { drop: [ALL] }
{{- end }}

{{/* Répartit les copies sur des nœuds différents */}}
{{- define "repartition" -}}
- maxSkew: 1
  topologyKey: kubernetes.io/hostname
  whenUnsatisfiable: ScheduleAnyway
  labelSelector: { matchLabels: { app.kubernetes.io/name: {{ . }} } }
  # Ne compte que les pods de la même version, pas ceux qui vont disparaître
  matchLabelKeys: [pod-template-hash]
{{- end }}
