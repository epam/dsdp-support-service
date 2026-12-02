# ddm-support-service

![Version: 0.1.0](https://img.shields.io/badge/Version-0.1.0-informational?style=flat-square) ![Type: application](https://img.shields.io/badge/Type-application-informational?style=flat-square) ![AppVersion: 0.1.0](https://img.shields.io/badge/AppVersion-0.1.0-informational?style=flat-square)

Helm chart for ddm-support-service

**Homepage:** <https://github.com/epam/dsdp-support-service>

## Maintainers

| Name | Email | Url |
| ---- | ------ | --- |
| DEV Team |  |  |

## Source Code

* <https://github.com/epam/dsdp-support-service>

## Values

| Key | Type | Default | Description |
|-----|------|---------|-------------|
| affinity | object | `{}` |  |
| automountServiceAccountToken | bool | `false` |  |
| autoscaling.hpa.enabled | bool | `false` |  |
| autoscaling.hpa.maxReplicas | int | `3` |  |
| autoscaling.hpa.minReplicas | int | `1` |  |
| certificate.issuerName | string | `""` |  |
| certificate.kafka.enabled | bool | `false` |  |
| certificate.postgres.enabled | bool | `false` |  |
| clusterName | string | `""` |  |
| config.audit.kafka.schemaRegistryUrl | string | `""` |  |
| config.datasource.connectionTimeout | int | `4000` |  |
| config.datasource.maxPoolSize | int | `10` |  |
| config.documentMetadata.scheduled.cleanDocuments.batchSize | int | `150` |  |
| config.documentMetadata.scheduled.cleanDocuments.cron | string | `"0 0 23 * * *"` |  |
| config.documentMetadata.scheduled.cleanDocuments.timezone | string | `"UTC"` |  |
| config.documentMetadata.scheduled.enabled | bool | `true` |  |
| config.documentMetadata.ttl | int | `7` |  |
| config.logging.aspect.enabled | bool | `false` |  |
| config.platform.whitelist[0] | string | `"/contact-us/submit"` |  |
| config.platform.whitelist[1] | string | `"/openapi"` |  |
| config.platform.whitelist[2] | string | `"/v3/api-docs/**"` |  |
| config.platform.whitelist[3] | string | `"/swagger-ui/**"` |  |
| config.server.max-http-request-header-size | string | `"32KB"` |  |
| config.tracing.samplingProbability | float | `0.1` |  |
| config.upload.allowedExtensions | string | `"pdf, txt, csv, jpg, jpeg, png, gif, bmp, mp4, heic"` |  |
| config.upload.maxFileSizeMb | int | `10` |  |
| container.extraEnvVars | string | `""` |  |
| container.extraVolumeMounts | string | `""` |  |
| container.extraVolumes | string | `""` |  |
| container.lifecycleHooks | object | `{}` |  |
| container.livenessProbe | string | `"httpGet:\n  path: /actuator/health/liveness\n  port: {{ .Values.container.port }}\n  httpHeaders:\n    - name: X-B3-Sampled\n      value: \"0\"\nfailureThreshold: 1\ninitialDelaySeconds: 60\nperiodSeconds: 20\nsuccessThreshold: 1\ntimeoutSeconds: 5\n"` |  |
| container.port | int | `8080` |  |
| container.readinessProbe | string | `"httpGet:\n  path: /actuator/health/readiness\n  port: {{ .Values.container.port }}\n  httpHeaders:\n    - name: X-B3-Sampled\n      value: \"0\"\nfailureThreshold: 30\ninitialDelaySeconds: 30\nperiodSeconds: 10\nsuccessThreshold: 1\ntimeoutSeconds: 1\n"` |  |
| container.resources | object | `{}` |  |
| container.securityContext.runAsUser | int | `1001` |  |
| container.startupProbe | string | `""` |  |
| dnsPolicy | string | `"ClusterFirst"` |  |
| email.address | string | `"support@example.com"` |  |
| email.enabled | bool | `false` |  |
| email.recipient | string | `""` |  |
| extraInitContainers | string | `""` |  |
| extraTrafficExcludeOutboundPorts | string | `""` |  |
| global.deploymentMode | string | `nil` |  |
| global.deploymentStrategy | string | `"RollingUpdate"` |  |
| global.imagePullSecrets | list | `[]` |  |
| global.imageRegistry | string | `nil` |  |
| image.digest | string | `""` |  |
| image.pullPolicy | string | `"IfNotPresent"` |  |
| image.pullSecrets[0] | string | `"regcred"` |  |
| image.repository | string | `"ddm-support-service"` |  |
| image.tag | string | `"latest"` |  |
| inbox.enabled | bool | `false` |  |
| inbox.keycloak.clientId | string | `"realm-admin"` |  |
| inbox.keycloak.realm | string | `"officer-portal"` |  |
| inbox.keycloak.secretName | string | `"keycloak-client-realm-admin-realm-officer-secret"` |  |
| inbox.role | string | `"admin"` |  |
| inbox.template | string | `"ddm-support-service-request"` |  |
| istio.authorizationPolicy.enabled | bool | `true` |  |
| istio.sidecar.enabled | bool | `true` |  |
| istio.sidecar.requestsLimitsEnabled | bool | `true` |  |
| istio.sidecar.resources.limits | object | `{}` |  |
| istio.sidecar.resources.requests | object | `{}` |  |
| kafka.bootstrapServers | string | `""` |  |
| kafka.numPartitions | int | `15` |  |
| kafka.replicationFactor | int | `1` |  |
| kafka.schemaRegistrySecretName | string | `""` |  |
| kafka.secretName | string | `""` |  |
| kafka.ssl.enabled | bool | `true` |  |
| keycloak.certificatesEndpoint | string | `"/protocol/openid-connect/certs"` |  |
| keycloak.realms[0] | string | `"citizen-portal"` |  |
| keycloak.realms[1] | string | `"officer-portal"` |  |
| keycloak.url | string | `""` |  |
| logLevel | string | `"info"` |  |
| nameOverride | string | `""` |  |
| nodeSelector | object | `{}` |  |
| podAnnotations | object | `{}` |  |
| postgres.appSecretName | string | `"postgresql-app-secrets"` |  |
| postgres.database | string | `"contact_us"` |  |
| postgres.databaseOverwrite | string | `""` |  |
| postgres.host | string | `""` |  |
| postgres.integrationSecretName | string | `"postgresql-connection-details"` |  |
| postgres.port | string | `""` |  |
| postgres.ssl.caFile | string | `"cacert"` |  |
| postgres.ssl.certFile | string | `"cert"` |  |
| postgres.ssl.defaultMode | int | `288` |  |
| postgres.ssl.enabled | bool | `false` |  |
| postgres.ssl.keyFile | string | `"key_der"` |  |
| postgres.ssl.mountPath | string | `"/etc/x509/pg"` |  |
| postgres.ssl.sslmode | string | `"require"` |  |
| replicas | int | `1` |  |
| s3.bucketName | string | `"support-service-bucket"` |  |
| s3.certificateAuthority.key | string | `"cacert"` |  |
| s3.certificateAuthority.mountPath | string | `"/etc/x509/s3"` |  |
| s3.certificateAuthority.private | bool | `false` |  |
| s3.certificateAuthority.secretName | string | `"minio-certificates"` |  |
| s3.credentialsSecretName | string | `"support-service-bucket"` |  |
| s3.url | string | `"http://minio:9000"` |  |
| schedulerName | string | `"default-scheduler"` |  |
| service.port | int | `8080` |  |
| service.type | string | `"ClusterIP"` |  |
| serviceAccount.create | bool | `true` |  |
| serviceAccount.name | string | `""` |  |
| serviceMonitor.enabled | bool | `false` |  |
| serviceMonitor.interval | string | `"15s"` |  |
| serviceMonitor.scrapePath | string | `"/actuator/prometheus"` |  |
| smtp.auth | bool | `true` |  |
| smtp.mode | string | `"STARTTLS"` |  |
| smtp.secretName | string | `""` |  |
| smtp.timeout | int | `15000` |  |
| terminationGracePeriodSeconds | int | `30` |  |
| tolerations | list | `[]` |  |
