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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.epam.digital.data.platform.supportservice.exception.ContactUsValidationException;
import com.epam.digital.data.platform.supportservice.spi.api.model.UploadFile;
import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

class UploadedFileValidatorTest {

  private static final long MAX_FILE_SIZE_MB = 10L;
  private static final List<String> ALLOWED_EXTENSIONS =
      List.of("pdf", "txt", "csv", "jpg", "jpeg", "png", "gif", "bmp", "mp4", "heic");

  private static final byte[] PNG_SIGNATURE =
      {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0x0D};
  private static final byte[] JPEG_SIGNATURE =
      {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10, 'J', 'F', 'I', 'F', 0};
  private static final byte[] BMP_SIGNATURE = {'B', 'M', 0x36, 0, 0, 0, 0, 0, 0, 0, 0x36, 0, 0, 0,
      0x28, 0, 0, 0, 1, 0, 0, 0, 1, 0, 0, 0, 1, 0, 0x18, 0, 0, 0, 0, 0};
  private static final byte[] MP4_SIGNATURE =
      {0, 0, 0, 0x18, 'f', 't', 'y', 'p', 'm', 'p', '4', '2', 0, 0, 0, 0};
  private static final byte[] HEIC_SIGNATURE =
      {0, 0, 0, 0x18, 'f', 't', 'y', 'p', 'h', 'e', 'i', 'c', 0, 0, 0, 0};

  private final UploadedFileValidator validator =
      new UploadedFileValidator(ALLOWED_EXTENSIONS, MAX_FILE_SIZE_MB);

  /** Sample file bytes whose signature matches the extension of the given filename. */
  private static byte[] sampleContent(String filename) {
    var dot = filename.lastIndexOf('.');
    var extension = dot < 0 ? "" : filename.substring(dot + 1).toLowerCase();
    return switch (extension) {
      case "pdf" -> "%PDF-1.4\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);
      case "txt" -> "plain text notes\n".getBytes(StandardCharsets.US_ASCII);
      case "csv" -> "name,value\nfoo,1\n".getBytes(StandardCharsets.US_ASCII);
      case "jpg", "jpeg" -> JPEG_SIGNATURE;
      case "png" -> PNG_SIGNATURE;
      case "gif" -> "GIF89a\u0001\u0000\u0001\u0000\u0000\u0000\u0000"
          .getBytes(StandardCharsets.US_ASCII);
      case "bmp" -> BMP_SIGNATURE;
      case "mp4" -> MP4_SIGNATURE;
      case "heic" -> HEIC_SIGNATURE;
      default -> "unknown".getBytes(StandardCharsets.US_ASCII);
    };
  }

  private static UploadFile file(String filename, long size) {
    return fileWithContent(filename, size, sampleContent(filename));
  }

  private static UploadFile fileWithContent(String filename, long size, byte[] content) {
    return UploadFile.builder()
        .id("doc-1")
        .filename(filename)
        .contentType("application/octet-stream")
        .size(size)
        .fileInputStream(new BufferedInputStream(new ByteArrayInputStream(content)))
        .build();
  }

  private void assertRejectedWith(UploadFile file, String code) {
    assertThatThrownBy(() -> validator.validate(file))
        .isInstanceOf(ContactUsValidationException.class)
        .extracting(e -> ((ContactUsValidationException) e).getCode())
        .isEqualTo(code);
  }

  @Test
  void shouldAcceptAllAllowedExtensionsWithMatchingContent() {
    for (String ext : ALLOWED_EXTENSIONS) {
      assertThatCode(() -> validator.validate(file("file." + ext, 1024L)))
          .as("Expected valid for extension: " + ext)
          .doesNotThrowAnyException();
    }
  }

  @Test
  void shouldAcceptExtensionInUpperCase() {
    assertThatCode(() -> validator.validate(file("DOCUMENT.PDF", 1024L)))
        .doesNotThrowAnyException();
  }

  @Test
  void shouldAcceptFileExactlyAtMaxSize() {
    assertThatCode(() -> validator.validate(file("file.pdf", MAX_FILE_SIZE_MB * 1024L * 1024L)))
        .doesNotThrowAnyException();
  }

  @Test
  void shouldRejectExtensionThatIsNotAllowed() {
    assertRejectedWith(file("malware.exe", 1024L), "FILE_EXTENSION_NOT_ALLOWED");
  }

  @Test
  void shouldRejectFileWithoutExtension() {
    assertRejectedWith(file("filename", 1024L), "FILE_EXTENSION_NOT_ALLOWED");
  }

  @Test
  void shouldRejectFilenameEndingWithDot() {
    assertRejectedWith(file("filename.", 1024L), "FILE_EXTENSION_NOT_ALLOWED");
  }

  @Test
  void shouldRejectEmptyFile() {
    assertRejectedWith(file("document.pdf", 0L), "FILE_EMPTY");
  }

  @Test
  void shouldRejectNegativeSize() {
    assertRejectedWith(file("document.pdf", -1L), "FILE_EMPTY");
  }

  @Test
  void shouldRejectFileOverTheSizeLimit() {
    assertRejectedWith(file("document.pdf", MAX_FILE_SIZE_MB * 1024L * 1024L + 1),
        "FILE_SIZE_EXCEEDED");
  }

  @Test
  void shouldRejectHtmlMarkupNamedAsTxt() {
    var html = "<html><script>alert(1)</script></html>".getBytes(StandardCharsets.US_ASCII);
    assertRejectedWith(fileWithContent("receipt.txt", html.length, html),
        "FILE_EXTENSION_NOT_ALLOWED");
  }

  @Test
  void shouldRejectTextNamedAsPdf() {
    var text = "just text".getBytes(StandardCharsets.US_ASCII);
    assertRejectedWith(fileWithContent("report.pdf", text.length, text),
        "FILE_EXTENSION_NOT_ALLOWED");
  }

  @Test
  void shouldRejectPngNamedAsJpg() {
    assertRejectedWith(fileWithContent("photo.jpg", PNG_SIGNATURE.length, PNG_SIGNATURE),
        "FILE_EXTENSION_NOT_ALLOWED");
  }

  @Test
  void shouldReportReadErrorWhenStreamCannotBeRead() {
    InputStream broken = new InputStream() {
      @Override
      public int read() throws IOException {
        throw new IOException("stream broken");
      }
    };
    var file = UploadFile.builder()
        .id("doc-1").filename("document.pdf").size(10).fileInputStream(broken).build();

    assertRejectedWith(file, "FILE_READ_ERROR");
  }

  @Test
  void shouldLeaveStreamReadableFromTheStartAfterValidation() throws IOException {
    var content = "%PDF-1.4\nbody\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);
    var file = fileWithContent("document.pdf", content.length, content);

    validator.validate(file);

    assertThat(file.getFileInputStream().readAllBytes()).isEqualTo(content);
  }
}
