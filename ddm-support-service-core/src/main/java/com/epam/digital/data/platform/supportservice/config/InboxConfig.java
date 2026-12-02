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

import com.epam.digital.data.platform.integration.idm.config.IdmClientServiceConfig;
import com.epam.digital.data.platform.integration.idm.factory.IdmServiceFactory;
import com.epam.digital.data.platform.supportservice.service.RoleMemberDirectory;
import com.epam.digital.data.platform.supportservice.service.impl.KeycloakRoleMemberDirectory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.util.StringUtils;

/** Wiring of the inbox channel, active only when {@code inbox.enabled=true}. */
@Configuration
@ConditionalOnProperty(prefix = "inbox", name = "enabled", havingValue = "true")
@EnableConfigurationProperties(InboxProperties.class)
@Import(IdmClientServiceConfig.class)
public class InboxConfig {

  @Bean
  @ConditionalOnMissingBean(RoleMemberDirectory.class)
  public RoleMemberDirectory roleMemberDirectory(
      IdmServiceFactory idmServiceFactory, InboxProperties properties) {
    var keycloak = properties.keycloak();
    if (keycloak == null
        || !StringUtils.hasText(keycloak.realm())
        || !StringUtils.hasText(keycloak.clientSecret())) {
      throw new IllegalStateException(
          "inbox.keycloak.realm and inbox.keycloak.client-secret must be set when "
              + "inbox.enabled=true");
    }
    return new KeycloakRoleMemberDirectory(idmServiceFactory.createIdmService(
        keycloak.realm(), keycloak.clientId(), keycloak.clientSecret()));
  }
}
