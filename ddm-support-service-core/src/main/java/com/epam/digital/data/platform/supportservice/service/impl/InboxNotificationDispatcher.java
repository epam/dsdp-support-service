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

import com.epam.digital.data.platform.notification.dto.ChannelObject;
import com.epam.digital.data.platform.notification.dto.NotificationCategory;
import com.epam.digital.data.platform.notification.dto.NotificationContextDto;
import com.epam.digital.data.platform.notification.dto.Recipient;
import com.epam.digital.data.platform.notification.dto.Recipient.RecipientRealm;
import com.epam.digital.data.platform.notification.dto.UserNotificationDto;
import com.epam.digital.data.platform.notification.dto.UserNotificationMessageDto;
import com.epam.digital.data.platform.starter.notifications.facade.UserNotificationFacade;
import com.epam.digital.data.platform.supportservice.config.InboxProperties;
import com.epam.digital.data.platform.supportservice.service.RoleMemberDirectory;
import com.epam.digital.data.platform.supportservice.spi.api.NotificationDispatcher;
import com.epam.digital.data.platform.supportservice.spi.api.SupportMessage;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Puts the message, as plain text and without attachments, into the inbox of every officer who
 * holds the configured role ({@code inbox.role}). The notification is published to the {@code
 * user-notifications} Kafka topic and delivered by ddm-notification-service, which renders the
 * body from the template named in {@code inbox.template}. Active only when {@code
 * inbox.enabled=true}; runs before the email dispatcher.
 */
@Slf4j
@Order(InboxNotificationDispatcher.ORDER)
@Component
@ConditionalOnProperty(prefix = "inbox", name = "enabled", havingValue = "true")
public class InboxNotificationDispatcher implements NotificationDispatcher {

  public static final int ORDER = 1;

  private static final String CHANNEL_INBOX = "inbox";
  private static final String MESSAGE_PARAMETER = "message";

  private final UserNotificationFacade notificationFacade;
  private final RoleMemberDirectory roleMemberDirectory;
  private final InboxProperties properties;
  private final String applicationName;

  public InboxNotificationDispatcher(
      UserNotificationFacade notificationFacade,
      RoleMemberDirectory roleMemberDirectory,
      InboxProperties properties,
      @Value("${spring.application.name}") String applicationName) {
    this.notificationFacade = notificationFacade;
    this.roleMemberDirectory = roleMemberDirectory;
    this.properties = properties;
    this.applicationName = applicationName;
  }

  @Override
  public void send(SupportMessage message) {
    var usernames = roleMemberDirectory.findUsernames(properties.role());
    if (usernames.isEmpty()) {
      log.warn("No user holds the role {}, nothing to put into the inbox", properties.role());
      return;
    }
    var recipients = usernames.stream().map(username -> toRecipient(username, message)).toList();
    notificationFacade.sendNotification(UserNotificationMessageDto.builder()
        .context(NotificationContextDto.builder()
            .system("Low-code Platform")
            .application(applicationName)
            .build())
        .notification(UserNotificationDto.builder()
            .title(message.title())
            .templateName(properties.template())
            .language(toIsoLanguage(message.language()))
            .category(NotificationCategory.SUPPORT)
            // the channel is set explicitly, the recipients' own channel settings do not apply
            .ignoreChannelPreferences(true)
            .build())
        .recipients(recipients)
        .build());
    log.info("Inbox notification sent to {} users with the role {}", recipients.size(),
        properties.role());
  }

  private Recipient toRecipient(String username, SupportMessage message) {
    var parameters = new HashMap<String, Object>();
    parameters.put(MESSAGE_PARAMETER, message.text());
    return Recipient.builder()
        .id(username)
        .realm(RecipientRealm.OFFICER)
        .channels(List.of(ChannelObject.builder().channel(CHANNEL_INBOX).build()))
        .parameters(parameters)
        .build();
  }

  /** ddm-notification-service falls back to its default language for {@code null}. */
  private static String toIsoLanguage(Locale locale) {
    if (locale == null) {
      return null;
    }
    var language = locale.getLanguage();
    return Arrays.asList(Locale.getISOLanguages()).contains(language) ? language : null;
  }
}
