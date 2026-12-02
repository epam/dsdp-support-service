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

import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Registers the JPA repository and entity of {@code ddm-file-storage}, which keeps the metadata of
 * uploaded files. They live outside this application's own base package, so the default scan
 * does not find them.
 */
@Configuration
@EnableJpaRepositories(basePackages = "com.epam.digital.data.platform.storage.file")
@EntityScan(basePackages = "com.epam.digital.data.platform.storage.file")
public class JpaConfig {
}
