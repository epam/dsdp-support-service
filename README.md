# ddm-support-service

A "Contact Us" service for the Digital Data Platform (DDM). It lets a platform user, logged in or
anonymous, send a message to the platform administrators, optionally with file attachments.

When a message is submitted, the service delivers it through the enabled channels, in this order:

1. **Inbox** (optional): a plain-text notification, without attachments, in the inbox of every
   administrator.
2. **Email** (optional): the message with its attachments, sent to a single support address.

Both channels are off by default and are switched on in the configuration.

## How it works

```
 user                       ddm-support-service                          other systems
  |  POST /contact-us/files        |                                          |
  |------------------------------->|  save file ---------------------------> Ceph / S3
  |<-- {id, filename, ...} --------|  save metadata ----------------------> PostgreSQL
  |                                |
  |  POST /contact-us/submit       |
  |  {..., attachments: [{id}]}    |
  |------------------------------->|  load attachments -------------------- Ceph / S3
  |                                |  inbox notification (no files) ------> Kafka --> ddm-notification-service
  |                                |  send email to the support address --> SMTP server
  |<-- {requestId} ----------------|  audit event ------------------------> Kafka
```

1. **Upload attachments (optional, authenticated users only).** Each file is uploaded with
   `POST /contact-us/files`; the response contains an `id`.
2. **Submit the request.** `POST /contact-us/submit` takes the form data and the attachment ids.
   Anonymous submissions are allowed.
3. **Deliver.** With `INBOX_ENABLED=true` the service looks up the users who hold the role
   `INBOX_ROLE` and publishes the notification to the `user-notifications` Kafka topic;
   ddm-notification-service puts it into their inboxes. Then, with `EMAIL_ENABLED=true`, it emails
   the message and the attachments to the address in `EMAIL_RECIPIENT`. If a channel fails, the
   request fails with an error and is not reported as submitted.
4. **Audit.** Submission, upload and deletion are written to the platform audit topic.

The message is delivered synchronously. Nothing is stored about the request itself, so if no
delivery channel is enabled the message is dropped (a warning is logged). If a channel is enabled but
fails, the request returns an error and a failure audit event is sent.

## Modules

The project is a multi-module Maven build.

| Module | Description |
|--------|-------------|
| `ddm-support-service-api` | Request/response DTOs (`api.dto`) and the extension interfaces (`spi.api`): `SupportRequestService`, `NotificationDispatcher`, `SupportMessage`, `MessageAttachment`. No Spring dependency. |
| `ddm-support-service-core` | REST controllers, the default `SupportRequestService`, the inbox and email implementations of `NotificationDispatcher`, error handling, audit and configuration. A library jar. |
| `ddm-support-service-client` | Feign clients for the REST API: `ContactUsClient` and `ContactUsFileClient`. The service address is read from `ddm-support-service.url`. |
| `ddm-support-service-app` | The runnable Spring Boot application. Contains only the main class and `application*.yaml`. |

Dependencies between the modules: `app` → `core` → `api`, `client` → `api`.

### Replacing the behaviour

The controllers in `core` only call `SupportRequestService` (submit a request, upload a file,
delete a file). The default implementation is registered by `SupportServiceAutoConfiguration`
and backs off as soon as an application declares its own bean of that type, so another
application can reuse the REST endpoints and put a different implementation under them.

### Adding a delivery channel

The inbox is served by `InboxNotificationDispatcher` and the email by `EmailNotificationDispatcher`.
To add another channel, implement `NotificationDispatcher` and enable it with a configuration flag.
The dispatcher decides who the recipients are. The service sends each message through every
enabled dispatcher, ordered by `@Order` (inbox 1, email 2). A `SupportMessage` carries the body in
both forms, `html()` for channels that render markup and `text()` for channels that show it as is,
together with the sender's language and the attachments.

## API

Interactive documentation is served at `/openapi` (Swagger UI) and `/v3/api-docs`.

### `POST /contact-us/files`

Uploads one attachment. `multipart/form-data` with a `file` part.

| Header | Required | Description |
|--------|----------|-------------|
| `X-Access-Token` | yes | JWT access token of the logged-in user |

Response `200`:

```json
{"id": "3fa85f64-5717-4562-b3fc-2c963f66afa6", "filename": "screenshot.png", "type": "image/png", "size": 204800}
```

The file is checked before it is stored. Its extension must be one of `config.upload.allowedExtensions`
(Helm value, default `pdf, txt, csv, jpg, jpeg, png, gif, bmp, mp4, heic`), its size must not exceed
`config.upload.maxFileSizeMb`, and its real content, detected from its bytes with Apache Tika, must
match the extension. The `Content-Type` sent by the client is ignored: the detected type is stored.
A rejected file gets `400` with one of these `messageKey` values, and a `FILE_UPLOAD_FAILED` event
in the audit trail:

| `messageKey` | Meaning |
|--------------|---------|
| `FILE_EXTENSION_NOT_ALLOWED` | The extension is not allowed, or the content does not match it |
| `FILE_EMPTY` | The file is empty |
| `FILE_SIZE_EXCEEDED` | The file is larger than the limit |
| `FILE_READ_ERROR` | The file could not be read |

An application that replaces `SupportRequestService` with its own implementation does not get this
check automatically: call `UploadedFileValidator.validate(file)` at the start of its `uploadFile`.

### `DELETE /contact-us/files/{id}`

Deletes a previously uploaded file, for example when the user removes an attachment before
submitting. Requires `X-Access-Token`. Returns `204`.

Only the user who uploaded the file can delete it: the uploader's Keycloak id (`sub`) is stored with the
file and compared with the token on delete. Any other user, or a file without a recorded owner, gets
`403`, and a `FILE_DELETE_DENIED` security event is written to the audit trail.

### `POST /contact-us/submit`

Submits the contact request. `X-Access-Token` is optional: send it for a logged-in user, omit it for
an anonymous one.

```json
{
  "fullName": "Jane Smith",
  "phone": "+12025550123",
  "email": "jane.smith@example.com",
  "organizationId": "ORG-123456",
  "applicationDescription": "I cannot sign in to my account after resetting my password.",
  "attachments": [{"id": "3fa85f64-5717-4562-b3fc-2c963f66afa6"}],
  "consent": true
}
```

| Field | Rules |
|-------|-------|
| `fullName` | required, 3–128 characters |
| `phone` | optional, international format (E.164), for example `+12025550123` |
| `email` | required, valid address, up to 320 characters |
| `organizationId` | optional, free text; format is validated by the frontend |
| `personalId` | optional, free text; format is validated by the frontend |
| `applicationDescription` | optional, up to 1500 characters |
| `attachments` | optional, up to 5 ids returned by `POST /contact-us/files` |
| `consent` | required, must be `true` |

Response `200`:

```json
{"requestId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890"}
```

Validation errors return `400`.

## Configuration

The service reads its configuration from `application.yaml` and environment variables.

### Delivery

| Variable | Default | Description |
|----------|---------|-------------|
| `INBOX_ENABLED` | `false` | Enables the inbox channel |
| `INBOX_ROLE` | `admin` | Keycloak realm role whose members get the notification |
| `INBOX_TEMPLATE` | `ddm-support-service-request` | Inbox notification template that renders the body, see below |
| `INBOX_KEYCLOAK_REALM` | | Realm the role members are looked up in, e.g. `dev-officer-portal`. Required when the inbox is enabled. |
| `INBOX_KEYCLOAK_CLIENT_ID` | `realm-admin` | Client used to read the users |
| `INBOX_KEYCLOAK_CLIENT_SECRET` | | Secret of that client. Required when the inbox is enabled. |
| `KEYCLOAK_URL` | | Keycloak base URL, e.g. `https://keycloak.example.com/auth`. Required when the inbox is enabled. |
| `USER_NOTIFICATIONS_TOPIC` | `user-notifications` | Topic read by ddm-notification-service |
| `EMAIL_RECIPIENT` | | The address every contact request is emailed to. Required when `EMAIL_ENABLED=true`; the service refuses to start without it. |
| `EMAIL_ENABLED` | `false` | Enables email delivery. Nothing is sent while it is `false`. |
| `EMAIL_SENDER_ADDRESS` | `support@example.com` | The `From` address of outgoing emails |
| `MAX_ATTACHMENT_SIZE` | `10MB` | Maximum size of one uploaded file |

SMTP is configured with the standard Spring properties (`spring.mail.host`, `spring.mail.port`,
`spring.mail.username`, `spring.mail.password`). 

#### Inbox

The notification is sent to the officers (realm `OFFICER` of ddm-notification-service) who hold
`INBOX_ROLE`. The service reads them from Keycloak with a confidential client that has the
`view-users` and `query-users` roles of `realm-management` (the platform's `realm-admin` client
fits). Only users that have the `fullName` attribute are found. The Kafka connection is the one of
the audit trail (`AUDIT_KAFKA_*`).

The message body is rendered by ddm-notification-service from an inbox notification template, so
the template has to be published with the registry regulations. Create the folder
`notifications/inbox/ddm-support-service-request` (a different name must be set in
`INBOX_TEMPLATE`) with two files:

```
notification.yml     title: "New contact request"
notification.ftl     ${message}
```

`message` is the text of the request, one `Label: value` line per field. The title is taken from the
message itself, so the one in `notification.yml` is only a default. Add a folder suffixed with the
language (`ddm-support-service-request-en`) to localise it; the language is taken from the
`Accept-Language` header of the request.

Publishing is asynchronous: the notification is handed to Kafka, and if the template is missing or
a user cannot be found, ddm-notification-service reports it in its own log, not to the sender.

Attachments are held in memory while a message is delivered, so keep the size limit and the
number of attachments (5) small.

### Storage and audit

| Variable | Default | Description |
|----------|---------|-------------|
| `CEPH_HTTP_ENDPOINT` | | S3-compatible endpoint |
| `CEPH_ACCESS_KEY`, `CEPH_SECRET_KEY` | | S3 credentials |
| `CEPH_BUCKET_NAME` | `bucket` | Bucket for attachments |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | | PostgreSQL, used for file metadata |
| `AUDIT_KAFKA_BOOTSTRAP` | | Kafka bootstrap servers for the audit topic |
| `AUDIT_KAFKA_TOPIC` | `audit-events` | Audit topic |
| `AUDIT_SCHEMA_REGISTRY_URL` | | Schema registry URL |
| `AUDIT_KAFKA_SSL_ENABLED` | `true` | Use TLS for Kafka and the schema registry |

## Build

Requires Java 21 and Maven. The platform libraries (`ddm-starter-*`,
`ddm-notification-service-email`, `ddm-file-storage`, `ddm-ceph-client`, ...) must be available in
your Maven repository.

```shell
mvn clean package
```

Run the unit tests only:

```shell
mvn test
```

## Run locally

`docker-compose.yml` starts the service together with everything it needs: PostgreSQL, an S3 mock,
Kafka with a schema registry (audit trail, inbox notifications), a small Keycloak mock that returns
two users for any role, and Mailpit (catches the outgoing emails).

```shell
mvn clean package -DskipTests
docker compose up --build
```

| What | Where |
|------|-------|
| Service, Swagger UI | http://localhost:8080, http://localhost:8080/openapi |
| Emails sent by the service | http://localhost:8025 (Mailpit) |
| Audit events (`audit-events`), inbox notifications (`user-notifications`) | http://localhost:3030 (Kafka UI) |
| Remote debugging | port `5005` |

The `local` profile (`application-local.yaml`) points the service at these containers, sends every
message to `admin@mock.com` and turns platform security off. The database table for the file
metadata is created from `docker-local/postgres/init.sql`; in a cluster it is created by the
liquibase pipeline.

With security off the signature of the token is not checked, but the file endpoints still read the
user id (`sub`) from it, so send a token with that claim. A token made for local tests:

```shell
python3 - <<'PY'
import base64, json
b = lambda o: base64.urlsafe_b64encode(json.dumps(o).encode()).rstrip(b"=").decode()
print(".".join([b({"alg": "RS256"}), b({"sub": "user-1", "preferred_username": "user-1"}), "c2ln"]))
PY
```

```shell
TOKEN=...   # the token from above
curl -F "file=@note.txt" -H "X-Access-Token: $TOKEN" localhost:8080/contact-us/files
curl -H 'Content-Type: application/json' localhost:8080/contact-us/submit -d '{
  "fullName": "Jane Smith", "phone": "+12025550123", "email": "jane.smith@example.com",
  "applicationDescription": "I cannot sign in.", "attachments": [{"id": "<id from the upload>"}],
  "consent": true}'
```

To run the jar without Docker, start those dependencies yourself and use
`java -jar ddm-support-service-app/target/ddm-support-service-app-*.jar --spring.profiles.active=local`
after replacing the container host names in `application-local.yaml` with `localhost`.

## Docker

```shell
mvn clean package
docker build -t ddm-support-service .
```

## Helm

The chart is in `deploy-templates`. The service also needs PostgreSQL, an S3-compatible storage and
Kafka with a schema registry (for the audit trail) in the cluster.

```shell
helm install ddm-support-service deploy-templates \
  --set clusterName=my-cluster \
  --set keycloak.url=https://keycloak.example.com/auth \
  --set kafka.bootstrapServers=kafka:9093 \
  --set config.audit.kafka.schemaRegistryUrl=https://schema-registry:8081 \
  --set kafka.secretName=kafka-user-secret \
  --set kafka.schemaRegistrySecretName=schema-registry-user-secret \
  --set email.enabled=true \
  --set email.recipient=admin@example.com \
  --set smtp.secretName=ddm-support-service-smtp
```

| Value | Description |
|-------|-------------|
| `keycloak.url` | Required while the Istio sidecar is enabled. Keycloak base URL, used to verify access tokens. |
| `keycloak.realms` | Realms whose access tokens are accepted (default `citizen-portal`, `officer-portal`). A realm's issuer is `<keycloak.url>/realms/<namespace>-<realm>`. |
| `istio.authorizationPolicy.*` | Rejects requests without a valid token, except to `publicPaths`. |
| `clusterName` | Prefix for the audit topic (`<clusterName>-<namespace>-audit-events`), the bucket and the database name |
| `inbox.enabled` | Turns on the inbox channel. Needs `keycloak.url`. |
| `inbox.role`, `inbox.template` | Role whose members get the notification (default `admin`) and the notification template (default `ddm-support-service-request`) |
| `inbox.keycloak.*` | `realm` (default `officer-portal`, used as `<namespace>-<realm>`), `clientId` (default `realm-admin`) and `secretName`, the secret with the client's `clientSecret` (default `keycloak-client-realm-admin-realm-officer-secret`) |
| `email.enabled` | Turns on email delivery |
| `email.recipient` | Required when email is enabled. The address every contact request is emailed to. |
| `email.address` | Sender (`From`) address |
| `smtp.secretName` | Required when email is enabled. The secret must contain `host`, `port`, `username` and `password`. |
| `smtp.mode` | `STARTTLS` (default, usually port 587), `SMTPS` (TLS from the start, usually port 465) or `DEV` (no encryption). Also `smtp.auth` and `smtp.timeout` (ms). |
| `serviceMonitor.enabled` | Creates a Prometheus `ServiceMonitor` that scrapes `/actuator/prometheus`. |
| `postgres.*` | Database `<clusterName>_<namespace>_<postgres.database>`. Host and port come from the secret `postgres.integrationSecretName` (`address`, `port`) or from `postgres.host` / `postgres.port`. Credentials come from the secret `postgres.appSecretName` (`contactUsSvcName`, `contactUsSvcPass`). `postgres.ssl.enabled` turns on TLS with client certificates. |
| `s3.*` | Endpoint `s3.url` and bucket `<clusterName>-<namespace>-<s3.bucketName>`. Credentials come from the secret `s3.credentialsSecretName` (`AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY`). Set `s3.certificateAuthority.private=true` if the storage uses a private CA. |
| `kafka.bootstrapServers` | Required. Kafka for the audit trail and the inbox notifications. |
| `config.audit.kafka.schemaRegistryUrl` | Required. Schema registry URL. |
| `kafka.ssl.enabled` | TLS with client certificates for Kafka and the schema registry (default `true`). The certificates come from the secrets `kafka.secretName` and `kafka.schemaRegistrySecretName` (`user.crt`, `user.key`, `ca.crt`), or from cert-manager when `certificate.kafka.enabled=true`. |
| `certificate.*` | Lets cert-manager issue the client certificates for Kafka and PostgreSQL. Requires `certificate.issuerName`. |
| `config.documentMetadata.*` | A scheduled job removes uploaded files that were never sent after `ttl` days (default 7). |

## Security

The service reads the claims of the `X-Access-Token` JWT (for the audit trail) but **does not verify
its signature**. Verification is done by the Istio sidecar, so the service must run with it
enabled (`istio.sidecar.enabled=true`, the default). The chart creates two Istio resources:

- a `RequestAuthentication` that verifies the signature and the issuer of the token against the
  Keycloak realms in `keycloak.realms`. A request with an invalid token is rejected, even on a public path;
- an `AuthorizationPolicy` that rejects requests without a valid token, except to the public paths
  (`istio.authorizationPolicy.publicPaths`): `/contact-us/submit`, Swagger UI, API docs and the
  health and metrics endpoints.

As a result, `/contact-us/submit` is open to anonymous users, and the file endpoints require a valid
access token. Without the sidecar the service would accept any self-made token, so do not expose it
without one.

The application's own `platform.security.whitelist` lists the same public paths.

## License

Licensed under the [Apache License 2.0](LICENSE.txt).
