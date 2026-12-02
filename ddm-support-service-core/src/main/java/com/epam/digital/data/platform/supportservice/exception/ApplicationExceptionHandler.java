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

package com.epam.digital.data.platform.supportservice.exception;

import com.epam.digital.data.platform.starter.errorhandling.BaseRestExceptionHandler;
import com.epam.digital.data.platform.starter.errorhandling.dto.SystemErrorDto;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * General exception handler. Falls back to {@link BaseRestExceptionHandler}'s defaults (validation
 * errors, access-denied, and uncaught exceptions all map to a standard error body), and adds the
 * rejection of an uploaded attachment.
 */
@Slf4j
@RestControllerAdvice
public class ApplicationExceptionHandler extends BaseRestExceptionHandler {

  private static final String MDC_TRACE_ID = "traceId";

  /**
   * Handle ContactUsValidationException: the uploaded attachment is rejected.
   */
  @ExceptionHandler(ContactUsValidationException.class)
  public ResponseEntity<SystemErrorDto> handleContactUsValidation(
      ContactUsValidationException exception) {
    log.error("Contact Us validation error: {}", exception.getMessage());
    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
        .body(SystemErrorDto.builder()
            .traceId(MDC.get(MDC_TRACE_ID))
            .code(String.valueOf(HttpStatus.BAD_REQUEST.value()))
            .message(exception.getMessage())
            .messageKey(exception.getCode())
            .build());
  }
}
