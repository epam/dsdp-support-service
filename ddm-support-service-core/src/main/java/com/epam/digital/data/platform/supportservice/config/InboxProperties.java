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

package com.epam.digital.data.platform.supportservice.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Settings of the inbox channel ({@code inbox.*}).
 *
 * @param role Keycloak realm role whose members receive the notification.
 * @param template name of the inbox notification template that renders the message body; it is
 *     published to ddm-notification-service from the registry regulations ({@code
 *     notifications/inbox}) and receives the message text as the {@code message} parameter.
 * @param keycloak the Keycloak realm that is searched for the members of the role.
 */
@ConfigurationProperties(prefix = "inbox")
public record InboxProperties(
    @DefaultValue("admin") String role,
    @DefaultValue("ddm-support-request") String template,
    Keycloak keycloak) {

  /**
   * @param realm realm of the role members, e.g. {@code <namespace>-officer-portal}.
   * @param clientId confidential client with the {@code view-users} and {@code query-users} roles
   *     of {@code realm-management}.
   * @param clientSecret secret of the client.
   */
  public record Keycloak(
      String realm, @DefaultValue("realm-admin") String clientId, String clientSecret) {
  }
}
