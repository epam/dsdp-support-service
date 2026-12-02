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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.epam.digital.data.platform.supportservice.api.dto.ContactUsRequest;
import com.epam.digital.data.platform.supportservice.api.dto.ContactUsResponse;
import com.epam.digital.data.platform.supportservice.spi.api.SupportRequestService;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ContactUsControllerTest {

  @Mock
  private SupportRequestService supportRequestService;

  @Test
  void shouldDelegateSubmissionToSupportRequestService() {
    var request = new ContactUsRequest();
    request.setFullName("Jane Doe");
    request.setPhone("+12025550123");
    request.setEmail("jane@example.com");
    request.setConsent(true);
    var expectedResponse = new ContactUsResponse("a1b2c3d4-e5f6-7890-abcd-ef1234567890");
    when(supportRequestService.submitContactRequest(request, "token", Locale.ENGLISH)).thenReturn(expectedResponse);

    var controller = new ContactUsController(supportRequestService);
    var response = controller.submitContact(request, "token", Locale.ENGLISH);

    assertThat(response).isEqualTo(expectedResponse);
    verify(supportRequestService).submitContactRequest(request, "token", Locale.ENGLISH);
  }
}
