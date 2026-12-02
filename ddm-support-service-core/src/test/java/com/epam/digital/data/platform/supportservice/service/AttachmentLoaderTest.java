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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.epam.digital.data.platform.storage.file.dto.FileDataDto;
import com.epam.digital.data.platform.storage.file.dto.FileMetadataDto;
import com.epam.digital.data.platform.storage.file.service.FormDataFileStorageService;
import com.epam.digital.data.platform.supportservice.api.dto.ContactUsRequest.FileInfo;
import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AttachmentLoaderTest {

  @Mock
  private FormDataFileStorageService storage;
  @InjectMocks
  private AttachmentLoader attachmentLoader;

  @Test
  void shouldReturnEmptyListWhenThereAreNoAttachments() {
    assertThat(attachmentLoader.load(null)).isEmpty();
    assertThat(attachmentLoader.load(List.of())).isEmpty();
  }

  @Test
  void shouldLoadFileContentWithDecodedNameAndContentType() {
    var id = UUID.randomUUID();
    when(storage.loadByKey(id.toString())).thenReturn(FileDataDto.builder()
        .content(new ByteArrayInputStream(new byte[] {1, 2, 3}))
        .metadata(FileMetadataDto.builder()
            .filename("my+report.pdf")
            .contentType("application/pdf")
            .build())
        .build());

    var result = attachmentLoader.load(List.of(new FileInfo(id)));

    assertThat(result).hasSize(1);
    assertThat(result.get(0).fileName()).isEqualTo("my report.pdf");
    assertThat(result.get(0).contentType()).isEqualTo("application/pdf");
    assertThat(result.get(0).content()).containsExactly(1, 2, 3);
  }

  @Test
  void shouldFallBackToOctetStreamWhenContentTypeIsUnknown() {
    var id = UUID.randomUUID();
    when(storage.loadByKey(id.toString())).thenReturn(FileDataDto.builder()
        .content(new ByteArrayInputStream(new byte[0]))
        .metadata(FileMetadataDto.builder().filename("data.bin").build())
        .build());

    var result = attachmentLoader.load(List.of(new FileInfo(id)));

    assertThat(result.get(0).contentType()).isEqualTo("application/octet-stream");
  }
}
