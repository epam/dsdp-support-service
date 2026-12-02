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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.epam.digital.data.platform.storage.file.dto.DocumentMetadata;
import com.epam.digital.data.platform.storage.file.dto.FileDataDto;
import com.epam.digital.data.platform.storage.file.dto.FileMetadataDto;
import com.epam.digital.data.platform.storage.file.service.DocumentMetadataService;
import com.epam.digital.data.platform.storage.file.service.FormDataFileStorageService;
import com.epam.digital.data.platform.starter.security.dto.JwtClaimsDto;
import com.epam.digital.data.platform.starter.security.jwt.TokenParser;
import com.epam.digital.data.platform.supportservice.audit.ContactUsAuditFacade;
import com.epam.digital.data.platform.supportservice.api.dto.ContactUsRequest;
import com.epam.digital.data.platform.supportservice.spi.api.model.UploadFile;
import com.epam.digital.data.platform.supportservice.exception.ContactUsValidationException;
import com.epam.digital.data.platform.supportservice.facade.NotificationFacade;
import com.epam.digital.data.platform.supportservice.validation.UploadedFileValidator;
import com.epam.digital.data.platform.supportservice.spi.api.MessageAttachment;
import com.epam.digital.data.platform.supportservice.spi.api.SupportMessage;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class DefaultSupportRequestServiceTest {

  @Mock
  private NotificationFacade notificationFacade;
  @Mock
  private AttachmentLoader attachmentLoader;
  @Mock
  private FormDataFileStorageService storage;
  @Mock
  private DocumentMetadataService documentMetadataService;
  @Mock
  private TokenParser tokenParser;
  @Mock
  private ContactUsAuditFacade contactUsAuditFacade;

  private DefaultSupportRequestService supportRequestService;

  private static JwtClaimsDto claimsOf(String subject) {
    var claims = new JwtClaimsDto();
    claims.setSubject(subject);
    return claims;
  }

  @BeforeEach
  void setUp() {
    supportRequestService = new DefaultSupportRequestService(
        notificationFacade, attachmentLoader, storage, documentMetadataService, tokenParser, contactUsAuditFacade,
        new UploadedFileValidator(List.of("pdf", "txt"), 10));
  }

  private static ByteArrayInputStream pdfContent() {
    return new ByteArrayInputStream("%PDF-1.4\n1 0 obj\n<<>>\nendobj\n%%EOF\n".getBytes(StandardCharsets.US_ASCII));
  }

  private SupportMessage captureMessage() {
    var captor = ArgumentCaptor.forClass(SupportMessage.class);
    verify(notificationFacade).notifySupport(captor.capture());
    return captor.getValue();
  }

  @Test
  void shouldNotifySupportAndReturnARequestId() {
    var request = new ContactUsRequest();
    request.setFullName("Jane Smith");
    request.setPhone("+12025550123");
    request.setEmail("jane.smith@example.com");
    request.setApplicationDescription("Cannot sign in");
    request.setConsent(true);

    var response = supportRequestService.submitContactRequest(request, "token", Locale.ENGLISH);

    assertThat(response.requestId()).isNotBlank();
    assertThat(UUID.fromString(response.requestId())).isNotNull();

    var message = captureMessage();
    assertThat(message.title()).contains("Jane Smith");
    assertThat(message.language()).isEqualTo(Locale.ENGLISH);
    assertThat(message.attachments()).isEmpty();
    verify(contactUsAuditFacade).sendRequestSubmittedAudit(response.requestId(), "token");
  }

  @Test
  void shouldIncludeIdsInTheMessageOnlyWhenProvided() {
    var withIds = new ContactUsRequest();
    withIds.setFullName("Jane Smith");
    withIds.setPhone("+12025550123");
    withIds.setEmail("jane.smith@example.com");
    withIds.setOrganizationId("ORG-1");
    withIds.setPersonalId(" ");
    withIds.setConsent(true);

    supportRequestService.submitContactRequest(withIds, "token", Locale.ENGLISH);

    var message = captureMessage();
    assertThat(message.html()).contains("Organization ID").contains("ORG-1")
        .doesNotContain("Personal ID");
    assertThat(message.text()).contains("Organization ID: ORG-1").doesNotContain("Personal ID");
  }

  @Test
  void shouldEscapeUserInputInTheMessage() {
    var request = new ContactUsRequest();
    request.setFullName("Jane <b>Smith</b>");
    request.setPhone("+12025550123");
    request.setEmail("jane.smith@example.com");
    request.setConsent(true);

    supportRequestService.submitContactRequest(request, "token", Locale.ENGLISH);

    var message = captureMessage();
    assertThat(message.html()).contains("Jane &lt;b&gt;Smith&lt;/b&gt;").doesNotContain("<b>");
    assertThat(message.text()).contains("Full name: Jane <b>Smith</b>");
  }

  @Test
  void shouldDeliverLoadedAttachmentsWithTheMessage() {
    var fileId = UUID.randomUUID();
    var request = new ContactUsRequest();
    request.setFullName("Jane Smith");
    request.setPhone("+12025550123");
    request.setEmail("jane.smith@example.com");
    request.setAttachments(List.of(new ContactUsRequest.FileInfo(fileId)));
    request.setConsent(true);
    var attachments = List.of(new MessageAttachment("report.pdf", "application/pdf", new byte[] {1}));
    when(attachmentLoader.load(request.getAttachments())).thenReturn(attachments);

    supportRequestService.submitContactRequest(request, "token", Locale.ENGLISH);

    assertThat(captureMessage().attachments()).isEqualTo(attachments);
  }

  @Test
  void shouldSendSubmissionFailedAuditAndRethrowWhenDispatchFails() {
    var request = new ContactUsRequest();
    request.setFullName("Jane Doe");
    request.setPhone("+12025550123");
    request.setEmail("jane@example.com");
    request.setConsent(true);
    doThrow(new RuntimeException("boom"))
        .when(notificationFacade).notifySupport(any());

    assertThatThrownBy(() -> supportRequestService.submitContactRequest(request, "token", Locale.ENGLISH))
        .isInstanceOf(RuntimeException.class);

    verify(contactUsAuditFacade).sendRequestSubmissionFailedAudit(anyString(), eq("token"), any());
    verify(contactUsAuditFacade, never()).sendRequestSubmittedAudit(anyString(), anyString());
  }

  @Test
  void shouldUploadFileAndSendAudit() {
    var fileDto = UploadFile.builder()
        .id("doc-1")
        .filename("passport.pdf")
        .contentType("application/pdf")
        .size(1024)
        .fileInputStream(pdfContent())
        .build();
    when(tokenParser.parseClaims("token")).thenReturn(claimsOf("user-1"));
    when(storage.save(eq("doc-1"), any(FileDataDto.class))).thenReturn(FileMetadataDto.builder()
        .filename("passport.pdf")
        .contentType("application/pdf")
        .contentLength(1024L)
        .build());

    var response = supportRequestService.uploadFile(fileDto, "token");

    assertThat(response.getId()).isEqualTo("doc-1");
    assertThat(response.getFilename()).isEqualTo("passport.pdf");
    verify(documentMetadataService).save(null, "doc-1", Map.of("ownerId", "user-1"));
    verify(contactUsAuditFacade).sendFileUploadedAudit("doc-1", "passport.pdf", "token");
  }

  @Test
  void shouldStoreServerDetectedContentTypeIgnoringClientDeclaredType() {
    var fileDto = UploadFile.builder()
        .id("doc-1")
        .filename("passport.pdf")
        .contentType("text/html")
        .size(1024)
        .fileInputStream(pdfContent())
        .build();
    when(tokenParser.parseClaims("token")).thenReturn(claimsOf("user-1"));
    when(storage.save(eq("doc-1"), any(FileDataDto.class))).thenReturn(FileMetadataDto.builder()
        .filename("passport.pdf").contentType("application/pdf").contentLength(1024L).build());

    supportRequestService.uploadFile(fileDto, "token");

    var captor = ArgumentCaptor.forClass(FileDataDto.class);
    verify(storage).save(eq("doc-1"), captor.capture());
    assertThat(captor.getValue().getMetadata().getContentType()).isEqualTo("application/pdf");
  }

  @Test
  void shouldRejectUploadAndSendFailedAuditWhenContentDoesNotMatchExtension() {
    var html = "<html><script>alert(1)</script></html>".getBytes(StandardCharsets.US_ASCII);
    var fileDto = UploadFile.builder()
        .id("doc-1")
        .filename("receipt.txt")
        .contentType("text/html")
        .size(html.length)
        .fileInputStream(new ByteArrayInputStream(html))
        .build();

    assertThatThrownBy(() -> supportRequestService.uploadFile(fileDto, "token"))
        .isInstanceOf(ContactUsValidationException.class)
        .extracting(e -> ((ContactUsValidationException) e).getCode())
        .isEqualTo("FILE_EXTENSION_NOT_ALLOWED");

    verify(storage, never()).save(anyString(), any(FileDataDto.class));
    verify(contactUsAuditFacade).sendFileUploadFailedAudit(eq("doc-1"), eq("receipt.txt"), eq("token"), any());
  }

  @Test
  void shouldSendUploadFailedAuditAndRethrowWhenStorageFails() {
    var fileDto = UploadFile.builder()
        .id("doc-1")
        .filename("passport.pdf")
        .contentType("application/pdf")
        .size(1024)
        .fileInputStream(pdfContent())
        .build();
    when(tokenParser.parseClaims("token")).thenReturn(claimsOf("user-1"));
    when(storage.save(eq("doc-1"), any(FileDataDto.class))).thenThrow(new RuntimeException("ceph down"));

    assertThatThrownBy(() -> supportRequestService.uploadFile(fileDto, "token"))
        .isInstanceOf(RuntimeException.class);

    verify(contactUsAuditFacade).sendFileUploadFailedAudit(eq("doc-1"), eq("passport.pdf"), eq("token"), any());
  }

  @Test
  void shouldRejectUploadWhenTokenHasNoSubject() {
    var fileDto = UploadFile.builder()
        .id("doc-1")
        .filename("passport.pdf")
        .contentType("application/pdf")
        .size(1024)
        .fileInputStream(pdfContent())
        .build();
    when(tokenParser.parseClaims("token")).thenReturn(claimsOf(null));

    assertThatThrownBy(() -> supportRequestService.uploadFile(fileDto, "token"))
        .isInstanceOf(AccessDeniedException.class);

    verify(storage, never()).save(anyString(), any(FileDataDto.class));
    verify(contactUsAuditFacade).sendFileUploadFailedAudit(eq("doc-1"), eq("passport.pdf"), eq("token"), any());
  }

  @Test
  void shouldDeleteFileAndSendAuditWhenCallerIsTheOwner() {
    var id = UUID.randomUUID();
    when(tokenParser.parseClaims("token")).thenReturn(claimsOf("user-1"));
    when(documentMetadataService.findByDocumentId(id.toString())).thenReturn(Optional.of(
        DocumentMetadata.builder().documentId(id.toString()).documentMetadata(Map.of("ownerId", "user-1")).build()));

    supportRequestService.deleteFile(id, "token");

    verify(storage).delete(id.toString());
    verify(documentMetadataService).deleteByDocumentIds(List.of(id.toString()));
    verify(contactUsAuditFacade).sendFileDeletedAudit(id.toString(), "token");
  }

  @Test
  void shouldDenyDeleteAndSendAuditWhenCallerIsNotTheOwner() {
    var id = UUID.randomUUID();
    when(tokenParser.parseClaims("token")).thenReturn(claimsOf("user-2"));
    when(documentMetadataService.findByDocumentId(id.toString())).thenReturn(Optional.of(
        DocumentMetadata.builder().documentId(id.toString()).documentMetadata(Map.of("ownerId", "user-1")).build()));

    assertThatThrownBy(() -> supportRequestService.deleteFile(id, "token"))
        .isInstanceOf(AccessDeniedException.class);

    verify(storage, never()).delete(anyString());
    verify(documentMetadataService, never()).deleteByDocumentIds(any());
    verify(contactUsAuditFacade).sendFileDeleteDeniedAudit(eq(id.toString()), eq("token"), any(AccessDeniedException.class));
    verify(contactUsAuditFacade, never()).sendFileDeletedAudit(anyString(), anyString());
  }

  @Test
  void shouldDenyDeleteWhenTheFileHasNoRecordedOwner() {
    var id = UUID.randomUUID();
    when(tokenParser.parseClaims("token")).thenReturn(claimsOf("user-1"));
    when(documentMetadataService.findByDocumentId(id.toString())).thenReturn(Optional.empty());

    assertThatThrownBy(() -> supportRequestService.deleteFile(id, "token"))
        .isInstanceOf(AccessDeniedException.class);

    verify(storage, never()).delete(anyString());
    verify(contactUsAuditFacade).sendFileDeleteDeniedAudit(eq(id.toString()), eq("token"), any(AccessDeniedException.class));
  }
}
