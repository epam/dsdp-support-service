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

package com.epam.digital.data.platform.supportservice.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;

import com.epam.digital.data.platform.notification.email.dto.EmailRequest;
import com.epam.digital.data.platform.notification.email.service.MailService;
import com.epam.digital.data.platform.supportservice.spi.api.MessageAttachment;
import com.epam.digital.data.platform.supportservice.spi.api.SupportMessage;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EmailNotificationDispatcherTest {

  private static final String RECIPIENT = "support@example.com";

  @Mock
  private MailService mailService;

  private static SupportMessage message(List<MessageAttachment> attachments) {
    return new SupportMessage("Title", "<p>Message body</p>", "Message body", Locale.ENGLISH,
        attachments);
  }

  @Test
  void shouldSendEmailToTheConfiguredAddress() {
    var dispatcher = new EmailNotificationDispatcher(mailService, RECIPIENT);

    dispatcher.send(message(List.of()));

    var captor = ArgumentCaptor.forClass(EmailRequest.class);
    verify(mailService).send(captor.capture());
    assertThat(captor.getValue().getSubject()).isEqualTo("Title");
    assertThat(captor.getValue().getBody()).isEqualTo("<p>Message body</p>");
    assertThat(captor.getValue().getRecipients()).containsExactly(RECIPIENT);
    assertThat(captor.getValue().getAttachments()).isEmpty();
  }

  @Test
  void shouldAttachFilesToTheEmail() throws IOException {
    var dispatcher = new EmailNotificationDispatcher(mailService, RECIPIENT);
    var attachment = new MessageAttachment("report.pdf", "application/pdf", new byte[] {1, 2, 3});

    dispatcher.send(message(List.of(attachment)));

    var captor = ArgumentCaptor.forClass(EmailRequest.class);
    verify(mailService).send(captor.capture());
    assertThat(captor.getValue().getAttachments()).hasSize(1);
    var sent = captor.getValue().getAttachments().get(0);
    assertThat(sent.getFileName()).isEqualTo("report.pdf");
    assertThat(sent.getDataSource().getContentType()).isEqualTo("application/pdf");
    assertThat(sent.getDataSource().getInputStream().readAllBytes()).containsExactly(1, 2, 3);
  }

  @Test
  void shouldFailFastWhenRecipientIsNotConfigured() {
    assertThatThrownBy(() -> new EmailNotificationDispatcher(mailService, " "))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("email.recipient");
    assertThatThrownBy(() -> new EmailNotificationDispatcher(mailService, null))
        .isInstanceOf(IllegalStateException.class);
  }
}
