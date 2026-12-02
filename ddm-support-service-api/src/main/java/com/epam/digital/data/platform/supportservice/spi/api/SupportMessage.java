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

import java.util.List;
import java.util.Locale;

/**
 * A support message handed to a {@link NotificationDispatcher}. The same content is provided in
 * the representations the channels need, so each dispatcher picks the one that suits it.
 *
 * @param title short subject line.
 * @param html the body as an HTML document, for channels that render markup (email).
 * @param text the body as plain text, for channels that show it as is (inbox).
 * @param language preferred language of the sender, {@code null} if unknown.
 * @param attachments files to deliver with the message; never {@code null}, may be empty.
 */
public record SupportMessage(
    String title,
    String html,
    String text,
    Locale language,
    List<MessageAttachment> attachments) {

  public SupportMessage {
    attachments = List.copyOf(attachments);
  }

  @Override
  public List<MessageAttachment> attachments() {
    return List.copyOf(attachments);
  }
}
