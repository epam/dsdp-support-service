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

package com.epam.digital.data.platform.supportservice.validation;

import static java.util.Map.entry;

import com.epam.digital.data.platform.supportservice.dto.ValidationCode;
import com.epam.digital.data.platform.supportservice.exception.ContactUsValidationException;
import com.epam.digital.data.platform.supportservice.spi.api.model.UploadFile;
import com.epam.digital.data.platform.supportservice.util.ContentTypeDetector;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FilenameUtils;

/**
 * Checks an uploaded attachment before it is stored: the extension must be allowed, the size must
 * be within the limit and the real content of the file (detected from its bytes) must match the
 * extension. The Content-Type sent by the client is never trusted.
 *
 * <p>An application that replaces {@code SupportRequestService} with its own implementation should
 * call this validator at the start of its {@code uploadFile}.
 */
@Slf4j
@RequiredArgsConstructor
public class UploadedFileValidator {

  /**
   * Media types that the actual file bytes must have for each extension. An extension that is not
   * listed here can never pass the content check.
   */
  private static final Map<String, Set<String>> EXPECTED_MEDIA_TYPES = Map.ofEntries(
      entry("pdf", Set.of("application/pdf")),
      entry("txt", Set.of("text/plain")),
      entry("csv", Set.of("text/csv", "text/plain")),
      entry("jpg", Set.of("image/jpeg")),
      entry("jpeg", Set.of("image/jpeg")),
      entry("png", Set.of("image/png")),
      entry("gif", Set.of("image/gif")),
      entry("bmp", Set.of("image/bmp", "image/x-ms-bmp")),
      entry("mp4", Set.of("video/mp4", "video/quicktime")),
      entry("heic", Set.of("image/heic", "image/heif"))
  );

  private final List<String> allowedExtensions;
  private final long maxFileSizeMb;

  /**
   * Validates the file and leaves its stream at the start, so it can still be stored.
   *
   * @throws ContactUsValidationException with the {@link ValidationCode} name as code if the file
   *     is rejected
   */
  public void validate(UploadFile file) {
    var extension = FilenameUtils.getExtension(file.getFilename()).toLowerCase(Locale.ROOT);
    if (extension.isEmpty() || !allowedExtensions.contains(extension)) {
      throw reject(ValidationCode.FILE_EXTENSION_NOT_ALLOWED);
    }

    long size = file.getSize();
    if (size <= 0) {
      throw reject(ValidationCode.FILE_EMPTY);
    }
    if (size > maxFileSizeMb * 1024L * 1024L) {
      throw reject(ValidationCode.FILE_SIZE_EXCEEDED);
    }

    checkContentMatchesExtension(file, extension);
  }

  private void checkContentMatchesExtension(UploadFile file, String extension) {
    var expectedTypes = EXPECTED_MEDIA_TYPES.get(extension);
    if (expectedTypes == null) {
      throw reject(ValidationCode.FILE_EXTENSION_NOT_ALLOWED);
    }
    if (file.getFileInputStream() == null) {
      throw reject(ValidationCode.FILE_READ_ERROR);
    }
    try {
      var content = ContentTypeDetector.buffered(file.getFileInputStream());
      file.setFileInputStream(content);
      var detectedType = ContentTypeDetector.detect(content);
      if (!expectedTypes.contains(detectedType)) {
        log.warn("Rejected upload '{}': extension '{}' but content detected as '{}'",
            file.getFilename(), extension, detectedType);
        throw reject(ValidationCode.FILE_EXTENSION_NOT_ALLOWED);
      }
    } catch (IOException e) {
      log.warn("Failed to read upload '{}' for content check", file.getFilename(), e);
      throw reject(ValidationCode.FILE_READ_ERROR);
    }
  }

  private static ContactUsValidationException reject(ValidationCode code) {
    return new ContactUsValidationException(code.getLabel(), code.name());
  }
}
