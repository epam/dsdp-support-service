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

import com.epam.digital.data.platform.starter.audit.model.AuditSourceInfo;
import com.epam.digital.data.platform.starter.audit.model.AuditUserInfo;
import com.epam.digital.data.platform.starter.audit.model.EventType;
import com.epam.digital.data.platform.starter.audit.model.Status;
import com.epam.digital.data.platform.starter.audit.service.AbstractAuditFacade;
import com.epam.digital.data.platform.starter.audit.service.AuditService;
import com.epam.digital.data.platform.starter.security.jwt.TokenParser;
import java.time.Clock;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.MDC;

/**
 * Same audit events as {@code support-service}'s {@code ContactUsAuditFacade}.
 */
public class ContactUsAuditFacade extends AbstractAuditFacade {

  public static final String EVENT_REQUEST_SUBMITTED = "REQUEST_SUBMITTED";
  public static final String EVENT_REQUEST_SUBMISSION_FAILED = "REQUEST_SUBMISSION_FAILED";
  public static final String EVENT_FILE_UPLOADED = "FILE_UPLOADED";
  public static final String EVENT_FILE_UPLOAD_FAILED = "FILE_UPLOAD_FAILED";
  public static final String EVENT_FILE_DELETED = "FILE_DELETED";
  public static final String EVENT_FILE_DELETE_DENIED = "FILE_DELETE_DENIED";

  private static final String RESULT_SUCCESS = Status.SUCCESS.name();
  private static final String RESULT_FAILURE = Status.FAILURE.name();
  private static final String MDC_TRACE_ID_HEADER = "traceId";
  private static final String CONTEXT_REQUEST_ID = "requestId";
  private static final String CONTEXT_DOCUMENT_ID = "documentId";
  private static final String CONTEXT_FILE_NAME = "fileName";
  private static final String CONTEXT_ANONYMOUS = "anonymous";
  private static final String CONTEXT_RESULT = "result";
  private static final String CONTEXT_EXCEPTION = "exception";

  private final String sourceSystem;
  private final TokenParser tokenParser;

  public ContactUsAuditFacade(AuditService auditService, String appName, Clock clock, TokenParser tokenParser) {
    super(auditService, appName, clock);
    this.sourceSystem = appName;
    this.tokenParser = tokenParser;
  }

  public void sendRequestSubmittedAudit(String requestId, String token) {
    Map<String, Object> context = new HashMap<>();
    context.put(CONTEXT_REQUEST_ID, requestId);
    context.put(CONTEXT_ANONYMOUS, token == null);
    sendAudit(EventType.USER_ACTION, EVENT_REQUEST_SUBMITTED, RESULT_SUCCESS, context, token, null);
  }

  public void sendRequestSubmissionFailedAudit(String requestId, String token, Exception e) {
    Map<String, Object> context = new HashMap<>();
    context.put(CONTEXT_REQUEST_ID, requestId);
    context.put(CONTEXT_ANONYMOUS, token == null);
    sendAudit(EventType.USER_ACTION, EVENT_REQUEST_SUBMISSION_FAILED, RESULT_FAILURE, context, token, e);
  }

  public void sendFileUploadedAudit(String documentId, String fileName, String token) {
    Map<String, Object> context = new HashMap<>();
    context.put(CONTEXT_DOCUMENT_ID, documentId);
    context.put(CONTEXT_FILE_NAME, fileName);
    sendAudit(EventType.USER_ACTION, EVENT_FILE_UPLOADED, RESULT_SUCCESS, context, token, null);
  }

  public void sendFileUploadFailedAudit(String documentId, String fileName, String token, Exception e) {
    Map<String, Object> context = new HashMap<>();
    context.put(CONTEXT_DOCUMENT_ID, documentId);
    context.put(CONTEXT_FILE_NAME, fileName);
    sendAudit(EventType.USER_ACTION, EVENT_FILE_UPLOAD_FAILED, RESULT_FAILURE, context, token, e);
  }

  public void sendFileDeletedAudit(String documentId, String token) {
    Map<String, Object> context = new HashMap<>();
    context.put(CONTEXT_DOCUMENT_ID, documentId);
    sendAudit(EventType.USER_ACTION, EVENT_FILE_DELETED, RESULT_SUCCESS, context, token, null);
  }

  public void sendFileDeleteDeniedAudit(String documentId, String token, Exception e) {
    Map<String, Object> context = new HashMap<>();
    context.put(CONTEXT_DOCUMENT_ID, documentId);
    sendAudit(EventType.SECURITY_EVENT, EVENT_FILE_DELETE_DENIED, RESULT_FAILURE, context, token, e);
  }

  private void sendAudit(EventType eventType, String eventName, String result,
      Map<String, Object> context, String token, Exception exception) {
    var traceId = Optional.ofNullable(MDC.get(MDC_TRACE_ID_HEADER))
        .orElseGet(() -> UUID.randomUUID().toString());
    context.put(CONTEXT_RESULT, result);
    if (exception != null) {
      context.put(CONTEXT_EXCEPTION, exception.getMessage());
    }

    var sourceInfo = new AuditSourceInfo();
    sourceInfo.setSystem(sourceSystem);

    var event = createBaseAuditEvent(eventType, eventName, traceId)
        .setUserInfo(extractUserInfo(token))
        .setSourceInfo(sourceInfo)
        .setContext(context)
        .build();
    auditService.sendAudit(event);
  }

  private AuditUserInfo extractUserInfo(String token) {
    if (token == null) {
      return null;
    }
    try {
      var claims = tokenParser.parseClaims(token);
      var userKeycloakId = claims.getSubject();
      var userName = claims.getPreferredUsername();
      if (userKeycloakId == null && userName == null) {
        return null;
      }
      var userInfo = new AuditUserInfo();
      userInfo.setUserKeycloakId(userKeycloakId);
      userInfo.setUserName(userName);
      return userInfo;
    } catch (Exception e) {
      return null;
    }
  }
}
