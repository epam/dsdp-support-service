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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.epam.digital.data.platform.notification.dto.NotificationCategory;
import com.epam.digital.data.platform.notification.dto.Recipient.RecipientRealm;
import com.epam.digital.data.platform.notification.dto.UserNotificationMessageDto;
import com.epam.digital.data.platform.starter.notifications.facade.UserNotificationFacade;
import com.epam.digital.data.platform.supportservice.config.InboxProperties;
import com.epam.digital.data.platform.supportservice.service.RoleMemberDirectory;
import com.epam.digital.data.platform.supportservice.spi.api.MessageAttachment;
import com.epam.digital.data.platform.supportservice.spi.api.SupportMessage;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class InboxNotificationDispatcherTest {

  @Mock
  private UserNotificationFacade notificationFacade;
  @Mock
  private RoleMemberDirectory roleMemberDirectory;

  private InboxNotificationDispatcher dispatcher;

  @BeforeEach
  void setUp() {
    var properties = new InboxProperties("admin", "support-request",
        new InboxProperties.Keycloak("dev-officer-portal", "realm-admin", "secret"));
    dispatcher = new InboxNotificationDispatcher(
        notificationFacade, roleMemberDirectory, properties, "ddm-support-service");
  }

  private static SupportMessage message(Locale language) {
    return new SupportMessage("New contact request", "<p>html</p>", "Full name: Jane", language,
        List.of(new MessageAttachment("report.pdf", "application/pdf", new byte[] {1})));
  }

  private UserNotificationMessageDto sent() {
    var captor = ArgumentCaptor.forClass(UserNotificationMessageDto.class);
    verify(notificationFacade).sendNotification(captor.capture());
    return captor.getValue();
  }

  @Test
  void shouldSendOneNotificationToEveryMemberOfTheRole() {
    when(roleMemberDirectory.findUsernames("admin")).thenReturn(List.of("kate", "john"));

    dispatcher.send(message(Locale.ENGLISH));

    var notification = sent();
    assertThat(notification.getRecipients()).hasSize(2);
    assertThat(notification.getRecipients()).extracting("id").containsExactly("kate", "john");
    assertThat(notification.getRecipients()).allSatisfy(recipient -> {
      assertThat(recipient.getRealm()).isEqualTo(RecipientRealm.OFFICER);
      assertThat(recipient.getChannels()).extracting("channel").containsExactly("inbox");
      assertThat(recipient.getParameters()).containsEntry("message", "Full name: Jane");
    });
  }

  @Test
  void shouldDescribeTheNotificationForTheTemplate() {
    when(roleMemberDirectory.findUsernames("admin")).thenReturn(List.of("kate"));

    dispatcher.send(message(Locale.ENGLISH));

    var notification = sent();
    assertThat(notification.getNotification().getTitle()).isEqualTo("New contact request");
    assertThat(notification.getNotification().getTemplateName()).isEqualTo("support-request");
    assertThat(notification.getNotification().getLanguage()).isEqualTo("en");
    assertThat(notification.getNotification().getCategory()).isEqualTo(NotificationCategory.SUPPORT);
    assertThat(notification.getNotification().isIgnoreChannelPreferences()).isTrue();
    assertThat(notification.getContext().getApplication()).isEqualTo("ddm-support-service");
  }

  @Test
  void shouldLeaveTheLanguageEmptyWhenItIsUnknown() {
    when(roleMemberDirectory.findUsernames("admin")).thenReturn(List.of("kate"));

    dispatcher.send(message(Locale.ROOT));

    assertThat(sent().getNotification().getLanguage()).isNull();
  }

  @Test
  void shouldNotSendWhenNobodyHoldsTheRole() {
    when(roleMemberDirectory.findUsernames("admin")).thenReturn(List.of());

    dispatcher.send(message(Locale.ENGLISH));

    verify(notificationFacade, never()).sendNotification(any());
  }
}
