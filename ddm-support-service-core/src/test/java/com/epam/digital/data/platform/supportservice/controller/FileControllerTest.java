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

package com.epam.digital.data.platform.supportservice.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.epam.digital.data.platform.supportservice.spi.api.model.UploadFile;
import com.epam.digital.data.platform.supportservice.api.dto.UploadResponse;
import com.epam.digital.data.platform.supportservice.spi.api.SupportRequestService;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

@ExtendWith(MockitoExtension.class)
class FileControllerTest {

  @Mock
  private SupportRequestService supportRequestService;

  @Test
  void shouldUploadFile() throws Exception {
    var file = new MockMultipartFile("file", "passport.pdf", "application/pdf", new byte[]{1, 2, 3});
    var expectedResponse = UploadResponse.builder().id("doc-1").filename("passport.pdf").build();
    when(supportRequestService.uploadFile(any(UploadFile.class), eq("token")))
        .thenReturn(expectedResponse);

    var controller = new FileController(supportRequestService);
    var response = controller.uploadFile(file, "token");

    assertThat(response).isEqualTo(expectedResponse);
  }

  @Test
  void shouldDeleteFile() {
    var id = UUID.randomUUID();

    var controller = new FileController(supportRequestService);
    controller.deleteFile(id, "token");

    verify(supportRequestService).deleteFile(id, "token");
  }
}
