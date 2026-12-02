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

package com.epam.digital.data.platform.supportservice.util;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import org.apache.commons.io.input.CloseShieldInputStream;
import org.apache.tika.detect.DefaultDetector;
import org.apache.tika.detect.Detector;
import org.apache.tika.io.TikaInputStream;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.ParseContext;

/**
 * Detects the content type of an uploaded file from its bytes (Apache Tika), never from the
 * filename or the client-declared Content-Type.
 */
public final class ContentTypeDetector {

  private static final Detector DETECTOR = new DefaultDetector();

  private ContentTypeDetector() {
  }

  /**
   * Returns the stream as a {@link BufferedInputStream}, which supports the mark/reset needed
   * for detection. Streams that are already buffered are returned as is.
   */
  public static BufferedInputStream buffered(InputStream input) {
    return input instanceof BufferedInputStream buffered ? buffered : new BufferedInputStream(input);
  }

  /**
   * Detects the base media type (without parameters, e.g. {@code application/pdf}) and restores
   * the stream position so the caller can still read the full content.
   *
   * @param input buffered, caller-owned stream positioned at the start of the file
   * @return detected base media type, lower case
   * @throws IOException if the stream cannot be read or restored
   */
  public static String detect(BufferedInputStream input) throws IOException {
    input.mark(Integer.MAX_VALUE);
    try (var tikaInput = TikaInputStream.get(CloseShieldInputStream.wrap(input))) {
      tikaInput.enableRewind();
      var mediaType = DETECTOR.detect(tikaInput, new Metadata(), new ParseContext());
      return mediaType.getBaseType().toString();
    } finally {
      input.reset();
    }
  }
}
