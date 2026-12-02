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
package com.epam.digital.data.platform.supportservice.spi.api;

import com.epam.digital.data.platform.supportservice.api.dto.ContactUsRequest;
import com.epam.digital.data.platform.supportservice.api.dto.ContactUsResponse;
import com.epam.digital.data.platform.supportservice.api.dto.UploadResponse;
import com.epam.digital.data.platform.supportservice.spi.api.model.UploadFile;
import java.util.Locale;
import java.util.UUID;

/**
 * Support request scenarios behind the REST endpoints. The controllers in the core module only
 * call this interface, so the behaviour can be replaced: the core module registers a default
 * implementation that backs off as soon as the application declares its own bean of this type.
 */
public interface SupportRequestService {

  /**
   * Handles a submitted Contact Us request.
   *
   * @param token JWT of the caller, {@code null} for an anonymous request.
   * @param language language requested by the caller ({@code Accept-Language}).
   */
  ContactUsResponse submitContactRequest(ContactUsRequest request, String token, Locale language);

  /** Stores an attachment, so that it can be referenced by a later request. */
  UploadResponse uploadFile(UploadFile file, String token);

  /** Deletes an attachment that was uploaded earlier. */
  void deleteFile(UUID id, String token);
}
