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

package com.epam.digital.data.platform.supportservice.api.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Contact Us request sent by the frontend. Unknown fields (for example a captcha token) are ignored. */
@Data
public class ContactUsRequest {

  @NotBlank(message = "FULL_NAME_REQUIRED")
  @Size(min = 3, max = 128, message = "FULL_NAME_INVALID_LENGTH")
  private String fullName;

  @Pattern(regexp = "^$|^\\+[1-9]\\d{6,14}$", message = "CONTACT_NUMBER_INVALID_FORMAT")
  private String phone;

  @NotBlank(message = "EMAIL_ADDRESS_REQUIRED")
  @Email(message = "EMAIL_ADDRESS_INVALID_FORMAT")
  @Size(max = 320, message = "EMAIL_ADDRESS_TOO_LONG")
  private String email;

  /** Organization ID, optional. The format is validated by the frontend. */
  @JsonAlias("voen")
  private String organizationId;

  /** Personal ID, optional. The format is validated by the frontend. */
  @JsonAlias("pin")
  private String personalId;

  @Size(max = 1500, message = "APPLICATION_DESCRIPTION_TOO_LONG")
  private String applicationDescription;

  /** IDs returned by {@code POST /contact-us/files}. */
  @Valid
  @Size(max = 5, message = "ATTACHMENTS_TOO_MANY")
  private List<FileInfo> attachments;

  @NotNull(message = "CONSENT_NOT_VALID")
  @AssertTrue(message = "CONSENT_NOT_VALID")
  private Boolean consent;

  @Data
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class FileInfo {

    @NotNull(message = "ATTACHMENT_ID_REQUIRED")
    private UUID id;
  }
}
