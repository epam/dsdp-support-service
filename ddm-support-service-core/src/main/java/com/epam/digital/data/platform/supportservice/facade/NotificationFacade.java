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

import com.epam.digital.data.platform.supportservice.spi.api.NotificationDispatcher;
import com.epam.digital.data.platform.supportservice.spi.api.SupportMessage;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationFacade {

  /**
   * Every {@link NotificationDispatcher} enabled via configmap flags ({@code inbox.enabled},
   * {@code email.enabled}), in {@code @Order} sequence; empty if none is.
   */
  private final List<NotificationDispatcher> notificationDispatchers;

  /**
   * Delivers the message through every active {@link NotificationDispatcher}, in order. A failing
   * dispatcher does not stop the others; if any of them failed, the failure is rethrown afterwards
   * so the submission is not reported as successful while the message was lost.
   *
   * @throws IllegalStateException if at least one dispatcher failed to deliver the message.
   */
  public void notifySupport(SupportMessage message) {
    if (notificationDispatchers.isEmpty()) {
      log.warn("No notification dispatcher is enabled (inbox.enabled, email.enabled), "
          + "nothing to dispatch");
      return;
    }
    RuntimeException failure = null;
    for (var dispatcher : notificationDispatchers) {
      try {
        dispatcher.send(message);
      } catch (RuntimeException ex) {
        log.error("{} failed to deliver the message", dispatcher.getClass().getSimpleName(), ex);
        if (failure == null) {
          failure = ex;
        }
      }
    }
    if (failure != null) {
      throw new IllegalStateException("Failed to deliver the support message", failure);
    }
  }
}
