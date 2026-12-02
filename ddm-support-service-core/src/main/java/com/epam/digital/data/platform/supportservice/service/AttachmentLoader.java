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

import com.epam.digital.data.platform.storage.file.service.FormDataFileStorageService;
import com.epam.digital.data.platform.supportservice.api.dto.ContactUsRequest.FileInfo;
import com.epam.digital.data.platform.supportservice.spi.api.MessageAttachment;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Loads the files a user uploaded through {@code POST /contact-us/files} back from object storage,
 * so they can be delivered together with the contact request.
 */
@Component
@RequiredArgsConstructor
public class AttachmentLoader {

  private static final String DEFAULT_CONTENT_TYPE = "application/octet-stream";

  private final FormDataFileStorageService storage;

  /**
   * @param files attachments referenced by the request; may be {@code null}.
   * @return the file contents in the same order, empty if there are no attachments.
   */
  public List<MessageAttachment> load(List<FileInfo> files) {
    if (files == null || files.isEmpty()) {
      return List.of();
    }
    return files.stream().map(file -> load(file.getId().toString())).toList();
  }

  private MessageAttachment load(String key) {
    var file = storage.loadByKey(key);
    var metadata = file.getMetadata();
    try (var content = file.getContent()) {
      return new MessageAttachment(
          URLDecoder.decode(metadata.getFilename(), StandardCharsets.UTF_8),
          Optional.ofNullable(metadata.getContentType()).orElse(DEFAULT_CONTENT_TYPE),
          content.readAllBytes());
    } catch (IOException e) {
      throw new UncheckedIOException("Failed to read attachment " + key, e);
    }
  }
}
