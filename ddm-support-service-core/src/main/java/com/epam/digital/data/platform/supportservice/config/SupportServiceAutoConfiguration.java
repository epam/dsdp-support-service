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

import com.epam.digital.data.platform.starter.security.jwt.TokenParser;
import com.epam.digital.data.platform.storage.file.service.DocumentMetadataService;
import com.epam.digital.data.platform.storage.file.service.FormDataFileStorageService;
import com.epam.digital.data.platform.supportservice.audit.ContactUsAuditFacade;
import com.epam.digital.data.platform.supportservice.facade.NotificationFacade;
import com.epam.digital.data.platform.supportservice.service.AttachmentLoader;
import com.epam.digital.data.platform.supportservice.service.DefaultSupportRequestService;
import com.epam.digital.data.platform.supportservice.spi.api.SupportRequestService;
import com.epam.digital.data.platform.supportservice.validation.UploadedFileValidator;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

/**
 * Registers the default {@link SupportRequestService}. An application that declares its own bean
 * of that type replaces the default and keeps the REST controllers of this module.
 */
@AutoConfiguration
public class SupportServiceAutoConfiguration {

  @Bean
  @ConditionalOnMissingBean(UploadedFileValidator.class)
  public UploadedFileValidator uploadedFileValidator(
      @Value("${support-service.upload.allowed-extensions:pdf,txt,csv,jpg,jpeg,png,gif,bmp,mp4,heic}")
      List<String> allowedExtensions,
      @Value("${support-service.upload.max-file-size-mb:10}") long maxFileSizeMb) {
    return new UploadedFileValidator(allowedExtensions, maxFileSizeMb);
  }

  @Bean
  @ConditionalOnMissingBean(SupportRequestService.class)
  public SupportRequestService supportRequestService(
      NotificationFacade notificationFacade,
      AttachmentLoader attachmentLoader,
      FormDataFileStorageService storage,
      DocumentMetadataService documentMetadataService,
      TokenParser tokenParser,
      ContactUsAuditFacade contactUsAuditFacade,
      UploadedFileValidator uploadedFileValidator) {
    return new DefaultSupportRequestService(notificationFacade, attachmentLoader, storage,
        documentMetadataService, tokenParser, contactUsAuditFacade, uploadedFileValidator);
  }
}
