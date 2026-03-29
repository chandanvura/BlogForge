{{/*
Common labels applied to every K8s object in this chart.
Usage: {{ include "blogforge.labels" . | nindent 4 }}
*/}}
{{- define "blogforge.labels" -}}
helm.sh/chart: {{ .Chart.Name }}-{{ .Chart.Version }}
app.kubernetes.io/managed-by: {{ .Release.Service }}
app.kubernetes.io/instance: {{ .Release.Name }}
app.kubernetes.io/version: {{ .Chart.AppVersion | quote }}
{{- end }}

{{/*
Selector labels for user-service pods.
*/}}
{{- define "blogforge.userService.selectorLabels" -}}
app: user-service
release: {{ .Release.Name }}
{{- end }}

{{/*
Selector labels for post-service pods.
*/}}
{{- define "blogforge.postService.selectorLabels" -}}
app: post-service
release: {{ .Release.Name }}
{{- end }}
