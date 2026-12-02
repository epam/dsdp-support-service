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

import com.epam.digital.data.platform.integration.ceph.factory.CephS3Factory;
import com.epam.digital.data.platform.storage.file.config.FileDataCephStorageConfiguration;
import com.epam.digital.data.platform.storage.file.factory.FormDataFileStorageServiceFactory;
import com.epam.digital.data.platform.storage.file.repository.FormDataFileRepository;
import com.epam.digital.data.platform.storage.file.service.FormDataFileStorageService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/**
 * Form-data file storage beans, same as {@code support-service}'s {@code
 * FormDataFileServiceConfig}. File content goes to Ceph; metadata goes to Postgres via {@code
 * com.epam.digital.data.platform.storage.file.service.DocumentMetadataService} (JPA repository,
 * picked up automatically because {@code com.epam.digital.data.platform.storage.file} is one of
 * {@link com.epam.digital.data.platform.supportservice.DdmSupportServiceApplication}'s scanned
 * base packages).
 */
@Configuration
@Import(CephConfig.class)
public class FormDataFileServiceConfig {

  @Bean
  public FormDataFileStorageServiceFactory formDataFileStorageServiceFactory(CephS3Factory cephS3Factory) {
    return new FormDataFileStorageServiceFactory(cephS3Factory);
  }

  @Bean
  public FormDataFileStorageService formDataFileStorageService(
      FormDataFileStorageServiceFactory factory,
      FileDataCephStorageConfiguration config) {
    return factory.fromDataFileStorageService(config);
  }

  @Bean
  @ConditionalOnMissingBean
  public FormDataFileRepository formDataFileRepository(FormDataFileStorageServiceFactory factory,
      FileDataCephStorageConfiguration config) {
    return factory.newCephFormDataFileRepository(config);
  }
}
