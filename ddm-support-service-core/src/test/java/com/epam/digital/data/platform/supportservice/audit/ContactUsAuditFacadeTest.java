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

package com.epam.digital.data.platform.supportservice.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.epam.digital.data.platform.starter.audit.model.AuditEvent;
import com.epam.digital.data.platform.starter.audit.model.EventType;
import com.epam.digital.data.platform.starter.audit.model.Status;
import com.epam.digital.data.platform.starter.audit.service.AuditService;
import com.epam.digital.data.platform.starter.security.dto.JwtClaimsDto;
import com.epam.digital.data.platform.starter.security.jwt.TokenParser;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ContactUsAuditFacadeTest {

  @Mock
  private AuditService auditService;
  @Mock
  private TokenParser tokenParser;

  private ContactUsAuditFacade auditFacade;

  @BeforeEach
  void setUp() {
    var clock = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);
    auditFacade = new ContactUsAuditFacade(auditService, "ddm-support-service", clock, tokenParser);
  }

  @Test
  void shouldSendRequestSubmittedAuditAsAnonymousWhenTokenIsNull() {
    auditFacade.sendRequestSubmittedAudit("req-1", null);

    var event = captureAuditEvent();
    assertThat(event.getName()).isEqualTo(ContactUsAuditFacade.EVENT_REQUEST_SUBMITTED);
    assertThat(event.getEventType()).isEqualTo(EventType.USER_ACTION);
    assertThat(event.getContext()).containsEntry("requestId", "req-1")
        .containsEntry("anonymous", true)
        .containsEntry("result", Status.SUCCESS.name());
    assertThat(event.getUserInfo()).isNull();
  }

  @Test
  void shouldSendRequestSubmittedAuditWithUserInfoWhenTokenIsPresent() {
    var claims = new JwtClaimsDto();
    claims.setSubject("keycloak-id-1");
    claims.setPreferredUsername("jane.doe");
    when(tokenParser.parseClaims("token")).thenReturn(claims);

    auditFacade.sendRequestSubmittedAudit("req-1", "token");

    var event = captureAuditEvent();
    assertThat(event.getContext()).containsEntry("anonymous", false);
    assertThat(event.getUserInfo().getUserKeycloakId()).isEqualTo("keycloak-id-1");
    assertThat(event.getUserInfo().getUserName()).isEqualTo("jane.doe");
  }

  @Test
  void shouldSendRequestSubmissionFailedAuditWithExceptionMessage() {
    auditFacade.sendRequestSubmissionFailedAudit("req-1", null, new RuntimeException("boom"));

    var event = captureAuditEvent();
    assertThat(event.getName()).isEqualTo(ContactUsAuditFacade.EVENT_REQUEST_SUBMISSION_FAILED);
    assertThat(event.getContext()).containsEntry("result", Status.FAILURE.name())
        .containsEntry("exception", "boom");
  }

  @Test
  void shouldSendFileUploadedAudit() {
    auditFacade.sendFileUploadedAudit("doc-1", "passport.pdf", null);

    var event = captureAuditEvent();
    assertThat(event.getName()).isEqualTo(ContactUsAuditFacade.EVENT_FILE_UPLOADED);
    assertThat(event.getContext()).containsEntry("documentId", "doc-1")
        .containsEntry("fileName", "passport.pdf");
  }

  @Test
  void shouldSendFileUploadFailedAudit() {
    auditFacade.sendFileUploadFailedAudit("doc-1", "passport.pdf", null, new RuntimeException("ceph down"));

    var event = captureAuditEvent();
    assertThat(event.getName()).isEqualTo(ContactUsAuditFacade.EVENT_FILE_UPLOAD_FAILED);
    assertThat(event.getContext()).containsEntry("result", Status.FAILURE.name());
  }

  @Test
  void shouldSendFileDeletedAudit() {
    auditFacade.sendFileDeletedAudit("doc-1", null);

    var event = captureAuditEvent();
    assertThat(event.getName()).isEqualTo(ContactUsAuditFacade.EVENT_FILE_DELETED);
    assertThat(event.getContext()).containsEntry("documentId", "doc-1");
  }

  @Test
  void shouldTreatUnparsableTokenAsNoUserInfo() {
    when(tokenParser.parseClaims("bad-token")).thenThrow(new RuntimeException("invalid token"));

    auditFacade.sendRequestSubmittedAudit("req-1", "bad-token");

    var event = captureAuditEvent();
    assertThat(event.getUserInfo()).isNull();
  }

  private AuditEvent captureAuditEvent() {
    var captor = ArgumentCaptor.forClass(AuditEvent.class);
    verify(auditService).sendAudit(captor.capture());
    return captor.getValue();
  }

  @Test
  void shouldSendSecurityEventWhenFileDeleteIsDenied() {
    auditFacade.sendFileDeleteDeniedAudit("doc-1", "token", new RuntimeException("access denied"));

    var event = captureAuditEvent();
    assertThat(event.getEventType()).isEqualTo(EventType.SECURITY_EVENT);
    assertThat(event.getName()).isEqualTo(ContactUsAuditFacade.EVENT_FILE_DELETE_DENIED);
    assertThat(event.getContext())
        .containsEntry("documentId", "doc-1")
        .containsEntry("result", Status.FAILURE.name())
        .containsEntry("exception", "access denied");
  }

  @Test
  void shouldGenerateRequestIdWhenThereIsNoTraceId() {
    org.slf4j.MDC.remove("traceId");

    auditFacade.sendFileDeletedAudit("doc-1", "token");

    assertThat(captureAuditEvent().getRequestId()).isNotBlank();
  }
}
