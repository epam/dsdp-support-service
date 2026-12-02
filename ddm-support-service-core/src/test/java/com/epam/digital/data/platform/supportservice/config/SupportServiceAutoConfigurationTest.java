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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.epam.digital.data.platform.starter.security.jwt.TokenParser;
import com.epam.digital.data.platform.storage.file.service.DocumentMetadataService;
import com.epam.digital.data.platform.storage.file.service.FormDataFileStorageService;
import com.epam.digital.data.platform.supportservice.audit.ContactUsAuditFacade;
import com.epam.digital.data.platform.supportservice.facade.NotificationFacade;
import com.epam.digital.data.platform.supportservice.service.AttachmentLoader;
import com.epam.digital.data.platform.supportservice.service.DefaultSupportRequestService;
import com.epam.digital.data.platform.supportservice.spi.api.SupportRequestService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class SupportServiceAutoConfigurationTest {

  private final ApplicationContextRunner runner = new ApplicationContextRunner()
      .withConfiguration(AutoConfigurations.of(SupportServiceAutoConfiguration.class))
      // DocumentMetadataService is registered only when this property is set
      .withPropertyValues("data-platform.datasource.url=jdbc:test")
      .withBean(NotificationFacade.class, () -> mock(NotificationFacade.class))
      .withBean(AttachmentLoader.class, () -> mock(AttachmentLoader.class))
      .withBean(FormDataFileStorageService.class, () -> mock(FormDataFileStorageService.class))
      .withBean(DocumentMetadataService.class, () -> mock(DocumentMetadataService.class))
      .withBean(TokenParser.class, () -> mock(TokenParser.class))
      .withBean(ContactUsAuditFacade.class, () -> mock(ContactUsAuditFacade.class));

  @Test
  void shouldRegisterTheDefaultService() {
    runner.run(context -> assertThat(context)
        .hasSingleBean(SupportRequestService.class)
        .getBean(SupportRequestService.class).isInstanceOf(DefaultSupportRequestService.class));
  }

  @Test
  void shouldBackOffWhenTheApplicationProvidesItsOwnService() {
    var custom = mock(SupportRequestService.class);
    runner.withBean("customSupportRequestService", SupportRequestService.class, () -> custom)
        .run(context -> assertThat(context).hasSingleBean(SupportRequestService.class)
            .getBean(SupportRequestService.class).isSameAs(custom));
  }
}
