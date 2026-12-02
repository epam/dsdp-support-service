/*
 * Copyright 2026 EPAM Systems.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.epam.digital.data.platform.supportservice.service;

import com.epam.digital.data.platform.starter.security.jwt.TokenParser;
import com.epam.digital.data.platform.storage.file.dto.FileDataDto;
import com.epam.digital.data.platform.storage.file.dto.FileMetadataDto;
import com.epam.digital.data.platform.storage.file.service.DocumentMetadataService;
import com.epam.digital.data.platform.storage.file.service.FormDataFileStorageService;
import com.epam.digital.data.platform.supportservice.audit.ContactUsAuditFacade;
import com.epam.digital.data.platform.supportservice.api.dto.ContactUsRequest;
import com.epam.digital.data.platform.supportservice.api.dto.ContactUsResponse;
import com.epam.digital.data.platform.supportservice.api.dto.UploadResponse;
import com.epam.digital.data.platform.supportservice.dto.ValidationCode;
import com.epam.digital.data.platform.supportservice.exception.ContactUsValidationException;
import com.epam.digital.data.platform.supportservice.facade.NotificationFacade;
import com.epam.digital.data.platform.supportservice.spi.api.SupportMessage;
import com.epam.digital.data.platform.supportservice.spi.api.SupportRequestService;
import com.epam.digital.data.platform.supportservice.spi.api.model.UploadFile;
import com.epam.digital.data.platform.supportservice.util.ContentTypeDetector;
import com.epam.digital.data.platform.supportservice.validation.UploadedFileValidator;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;

/**
 * Default {@link SupportRequestService}: delivers the request synchronously through every active
 * {@code NotificationDispatcher} (see {@link NotificationFacade}). File content is kept in Ceph and
 * its metadata in Postgres; every scenario leaves an audit event. A file can only be deleted by the
 * user who uploaded it: the uploader's Keycloak id ({@code sub}) is stored in the file's metadata
 * and compared on delete.
 *
 * <p>Registered by {@code SupportServiceAutoConfiguration} unless the application provides its own
 * {@link SupportRequestService}.
 */
@Slf4j
@RequiredArgsConstructor
public class DefaultSupportRequestService implements SupportRequestService {

  /** Metadata key under which the Keycloak id ({@code sub}) of the uploader is stored. */
  static final String OWNER_ID = "ownerId";

  private final NotificationFacade notificationFacade;
  private final AttachmentLoader attachmentLoader;
  private final FormDataFileStorageService storage;
  private final DocumentMetadataService documentMetadataService;
  private final TokenParser tokenParser;
  private final ContactUsAuditFacade contactUsAuditFacade;
  private final UploadedFileValidator uploadedFileValidator;

  @Override
  public ContactUsResponse submitContactRequest(
      ContactUsRequest request, String token, Locale language) {
    var requestId = UUID.randomUUID().toString();
    try {
      var title = "New contact request from " + request.getFullName();
      var attachments = attachmentLoader.load(request.getAttachments());
      notificationFacade.notifySupport(new SupportMessage(title,
          RequestMessageFormatter.html(requestId, request),
          RequestMessageFormatter.text(requestId, request), language, attachments));
      contactUsAuditFacade.sendRequestSubmittedAudit(requestId, token);
    } catch (RuntimeException e) {
      log.error("Failed to submit contact request {}", requestId, e);
      contactUsAuditFacade.sendRequestSubmissionFailedAudit(requestId, token, e);
      throw e;
    }
    return new ContactUsResponse(requestId);
  }

  @Override
  public UploadResponse uploadFile(UploadFile fileDto, String token) {
    var documentId = fileDto.getId();
    try {
      uploadedFileValidator.validate(fileDto);
      var ownerId = tokenParser.parseClaims(token).getSubject();
      if (ownerId == null) {
        throw new AccessDeniedException("Access token has no subject");
      }
      var content = ContentTypeDetector.buffered(fileDto.getFileInputStream());
      var fileMetadata = buildFileMetadata(fileDto, detectContentType(content));
      var fileDataDto = FileDataDto.builder().content(content).metadata(fileMetadata).build();
      var uploadedFile = storage.save(documentId, fileDataDto);

      documentMetadataService.save(null, documentId, Map.of(OWNER_ID, ownerId));

      var response = UploadResponse.builder()
          .id(documentId)
          .filename(uploadedFile.getFilename())
          .size(uploadedFile.getContentLength())
          .type(uploadedFile.getContentType())
          .build();
      contactUsAuditFacade.sendFileUploadedAudit(documentId, fileDto.getFilename(), token);
      return response;
    } catch (RuntimeException e) {
      contactUsAuditFacade.sendFileUploadFailedAudit(documentId, fileDto.getFilename(), token, e);
      throw e;
    }
  }

  @Override
  @Transactional
  public void deleteFile(UUID id, String token) {
    var documentId = id.toString();
    var callerId = tokenParser.parseClaims(token).getSubject();
    var ownerId = documentMetadataService.findByDocumentId(documentId)
        .map(metadata -> metadata.getDocumentMetadata().get(OWNER_ID))
        .orElse(null);
    if (ownerId == null || !ownerId.equals(callerId)) {
      var denied = new AccessDeniedException("Current user is not the owner of the document");
      log.warn("User {} is not allowed to delete document {}", callerId, documentId);
      contactUsAuditFacade.sendFileDeleteDeniedAudit(documentId, token, denied);
      throw denied;
    }
    storage.delete(documentId);
    documentMetadataService.deleteByDocumentIds(List.of(documentId));
    contactUsAuditFacade.sendFileDeletedAudit(documentId, token);
  }

  private String detectContentType(BufferedInputStream content) {
    try {
      return ContentTypeDetector.detect(content);
    } catch (IOException e) {
      log.error("Failed to read uploaded file for content type detection", e);
      throw new ContactUsValidationException("Uploaded file could not be read",
          ValidationCode.FILE_READ_ERROR.name());
    }
  }

  /**
   * Builds storage metadata. The content type is the one detected from the file bytes on the
   * server, never the value declared by the client.
   */
  private FileMetadataDto buildFileMetadata(UploadFile uploadDocumentDto, String detectedContentType) {
    return FileMetadataDto.builder()
        .filename(URLEncoder.encode(uploadDocumentDto.getFilename(), StandardCharsets.UTF_8))
        .contentType(detectedContentType)
        .contentLength(uploadDocumentDto.getSize())
        .fieldName(URLEncoder.encode(uploadDocumentDto.getFilename(), StandardCharsets.UTF_8))
        .build();
  }
}
