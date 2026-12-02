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

package com.epam.digital.data.platform.supportservice.dto;

import java.util.Arrays;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

/** Validation codes returned to the client as {@code messageKey}, with their readable text. */
@Getter
@AllArgsConstructor
public enum ValidationCode {
  FILE_EMPTY("The uploaded file is empty."),
  FILE_SIZE_EXCEEDED("The file is larger than the allowed size."),
  FILE_EXTENSION_NOT_ALLOWED("The file format is not supported."),
  FILE_READ_ERROR("The uploaded file could not be read. Please try again.");

  final String label;

  @Nullable
  public static ValidationCode getInstance(String name) {
    return Arrays.stream(values())
        .filter(value -> value.name().equals(name)).findFirst()
        .orElse(null);
  }
}
