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

import com.epam.digital.data.platform.notification.email.dto.Attachment;
import com.epam.digital.data.platform.notification.email.dto.EmailRequest;
import com.epam.digital.data.platform.notification.email.service.MailService;
import com.epam.digital.data.platform.supportservice.spi.api.MessageAttachment;
import com.epam.digital.data.platform.supportservice.spi.api.NotificationDispatcher;
import com.epam.digital.data.platform.supportservice.spi.api.SupportMessage;
import jakarta.mail.util.ByteArrayDataSource;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Sends the message by email, over SMTP ({@link MailService}, from {@code
 * ddm-notification-service-email}), to the single address configured in {@code email.recipient}.
 * The HTML body and the attachments are sent. Active only when {@code email.enabled=true}; runs
 * after the inbox dispatcher.
 */
@Order(EmailNotificationDispatcher.ORDER)
@Component
@ConditionalOnProperty(prefix = "email", name = "enabled", havingValue = "true")
public class EmailNotificationDispatcher implements NotificationDispatcher {

  public static final int ORDER = 2;

  private final MailService mailService;
  private final String recipient;

  public EmailNotificationDispatcher(
      MailService mailService, @Value("${email.recipient:}") String recipient) {
    if (!StringUtils.hasText(recipient)) {
      throw new IllegalStateException("email.recipient must be set when email.enabled=true");
    }
    this.mailService = mailService;
    this.recipient = recipient;
  }

  @Override
  public void send(SupportMessage message) {
    mailService.send(EmailRequest.builder()
        .subject(message.title())
        .body(message.html())
        .recipients(List.of(recipient))
        .attachments(message.attachments().stream().map(this::toAttachment).toList())
        .build());
  }

  private Attachment toAttachment(MessageAttachment attachment) {
    var dataSource = new ByteArrayDataSource(attachment.content(), attachment.contentType());
    dataSource.setName(attachment.fileName());
    return Attachment.builder()
        .fileName(attachment.fileName())
        .dataSource(dataSource)
        .build();
  }
}
