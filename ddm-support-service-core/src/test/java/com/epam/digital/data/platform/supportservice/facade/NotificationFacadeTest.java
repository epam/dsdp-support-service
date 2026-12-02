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

package com.epam.digital.data.platform.supportservice.facade;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;

import com.epam.digital.data.platform.supportservice.spi.api.MessageAttachment;
import com.epam.digital.data.platform.supportservice.spi.api.NotificationDispatcher;
import com.epam.digital.data.platform.supportservice.spi.api.SupportMessage;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NotificationFacadeTest {

  private final SupportMessage message = new SupportMessage("Title", "<p>Message</p>", "Message",
      Locale.ENGLISH,
      List.of(new MessageAttachment("report.pdf", "application/pdf", new byte[] {1})));

  @Mock
  private NotificationDispatcher emailDispatcher;
  @Mock
  private NotificationDispatcher secondDispatcher;

  @Test
  void shouldDispatchThroughEveryActiveDispatcher() {
    var facade = new NotificationFacade(List.of(emailDispatcher, secondDispatcher));

    facade.notifySupport(message);

    verify(emailDispatcher).send(message);
    verify(secondDispatcher).send(message);
  }

  @Test
  void shouldDispatchInTheGivenOrder() {
    var facade = new NotificationFacade(List.of(secondDispatcher, emailDispatcher));

    facade.notifySupport(message);

    var order = inOrder(secondDispatcher, emailDispatcher);
    order.verify(secondDispatcher).send(message);
    order.verify(emailDispatcher).send(message);
  }

  @Test
  void shouldTryRemainingDispatchersAndThenRethrowWhenOneFails() {
    doThrow(new RuntimeException("smtp down"))
        .when(emailDispatcher).send(message);
    var facade = new NotificationFacade(List.of(emailDispatcher, secondDispatcher));

    assertThatThrownBy(() -> facade.notifySupport(message))
        .isInstanceOf(IllegalStateException.class)
        .hasRootCauseMessage("smtp down");

    verify(secondDispatcher).send(message);
  }

  @Test
  void shouldDoNothingWhenNoDispatcherIsActive() {
    var facade = new NotificationFacade(List.of());

    assertThatCode(() -> facade.notifySupport(message))
        .doesNotThrowAnyException();
  }
}
