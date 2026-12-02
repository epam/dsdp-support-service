{{- define "ddm-support-service.name" }}
{{- default .Chart.Name .Values.nameOverride | trunc 63 | trimSuffix "-" }}
{{- end }}

{{- define "ddm-support-service.chart" }}
{{- printf "%s-%s" .Chart.Name .Chart.Version | replace "+" "_" | trunc 63 | trimSuffix "-" }}
{{- end }}

{{- define "ddm-support-service.labels" }}
helm.sh/chart: {{ include "ddm-support-service.chart" . }}
{{ include "ddm-support-service.selectorLabels" . }}
{{- if .Chart.AppVersion }}
app.kubernetes.io/version: {{ .Chart.AppVersion | quote }}
{{- end }}
app.kubernetes.io/managed-by: {{ .Release.Service }}
{{- end }}

{{- define "ddm-support-service.selectorLabels" }}
app.kubernetes.io/name: {{ include "ddm-support-service.name" . }}
app.kubernetes.io/instance: {{ .Release.Name }}
{{- end }}

{{- define "ddm-support-service.serviceAccountName" }}
{{- if .Values.serviceAccount.create }}
{{- default (include "ddm-support-service.name" .) .Values.serviceAccount.name }}
{{- else }}
{{- default "default" .Values.serviceAccount.name }}
{{- end }}
{{- end }}

{{- define "ddm-support-service.istioResources" }}
{{- if .Values.istio.sidecar.resources.limits.cpu }}
sidecar.istio.io/proxyCPULimit: {{ .Values.istio.sidecar.resources.limits.cpu | quote }}
{{- end }}
{{- if .Values.istio.sidecar.resources.limits.memory }}
sidecar.istio.io/proxyMemoryLimit: {{ .Values.istio.sidecar.resources.limits.memory | quote }}
{{- end }}
{{- if .Values.istio.sidecar.resources.requests.cpu }}
sidecar.istio.io/proxyCPU: {{ .Values.istio.sidecar.resources.requests.cpu | quote }}
{{- end }}
{{- if .Values.istio.sidecar.resources.requests.memory }}
sidecar.istio.io/proxyMemory: {{ .Values.istio.sidecar.resources.requests.memory | quote }}
{{- end }}
{{- end }}

{{- define "ddm-support-service.certificate.kafkaSecretName" }}
{{- printf "%s-client-tls-kafka" (include "ddm-support-service.name" .) | trunc 63 | trimSuffix "-" }}
{{- end }}

{{- define "ddm-support-service.certificate.postgresSecretName" }}
{{- printf "%s-client-tls-postgres" (include "ddm-support-service.name" .) | trunc 63 | trimSuffix "-" }}
{{- end }}

{{- define "ddm-support-service.database.name" }}
{{- if .Values.postgres.databaseOverwrite }}
{{- .Values.postgres.databaseOverwrite }}
{{- else }}
{{- $clusterName := .Values.clusterName | replace "-" "_" }}
{{- $releaseNamespace := .Release.Namespace | replace "-" "_" }}
{{- printf "%s_%s_%s" $clusterName $releaseNamespace .Values.postgres.database }}
{{- end }}
{{- end }}

{{/*
Issuer and JWKS URI of a Keycloak realm. Realm names are prefixed with the release namespace.
Usage: include "ddm-support-service.keycloak.issuer" (dict "root" . "realm" "citizen-portal")
*/}}
{{- define "ddm-support-service.keycloak.issuer" }}
{{- printf "%s/realms/%s-%s" (required "keycloak.url is required when istio.sidecar.enabled=true" .root.Values.keycloak.url) .root.Release.Namespace .realm }}
{{- end }}

{{- define "ddm-support-service.keycloak.jwksUri" }}
{{- printf "%s%s" (include "ddm-support-service.keycloak.issuer" .) .root.Values.keycloak.certificatesEndpoint }}
{{- end }}
