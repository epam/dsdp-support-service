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

package com.epam.digital.data.platform.supportservice.spi.api;

/**
 * Delivers a support message to its recipients. Each delivery channel is one implementation,
 * enabled at deployment time by a configmap flag (see {@code application.yaml}); the
 * implementation decides who the recipients are:
 *
 * <ul>
 *   <li>{@code inbox.enabled=true} activates {@code InboxNotificationDispatcher}, which puts a
 *       plain-text notification (no attachments) into the inbox of every user holding the
 *       configured role.
 *   <li>{@code email.enabled=true} activates {@code EmailNotificationDispatcher}, which emails
 *       the single address configured in {@code email.recipient} over SMTP, with attachments.
 * </ul>
 *
 * {@code NotificationFacade} sends through every active dispatcher in {@code @Order} sequence
 * (inbox first, then email), so another channel can be added as one more implementation without
 * touching the rest of the service.
 */
public interface NotificationDispatcher {

  /**
   * @throws RuntimeException if the message could not be delivered.
   */
  void send(SupportMessage message);
}
