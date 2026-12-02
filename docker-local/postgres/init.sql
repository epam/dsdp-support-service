-- Local development only. In the cluster this table is created by the liquibase pipeline,
-- the service itself never creates tables (spring.jpa.hibernate.ddl-auto=none).
-- Mirrors the entity com.epam.digital.data.platform.storage.file.dto.DocumentMetadata (ddm-file-storage).
CREATE TABLE IF NOT EXISTS application_digital_document (
    document_id       VARCHAR(255) NOT NULL PRIMARY KEY,
    application_id    VARCHAR(255),
    document_metadata JSON,
    created_at        TIMESTAMP    NOT NULL,
    CONSTRAINT uk_application_digital_document UNIQUE (application_id, document_id)
);
