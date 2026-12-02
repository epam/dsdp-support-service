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
package com.epam.digital.data.platform.supportservice.client;

import com.epam.digital.data.platform.supportservice.api.dto.UploadResponse;
import java.util.UUID;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

/**
 * Feign REST client for Contact Us attachments. The service address is taken from the {@code
 * ddm-support-service.url} property.
 */
@FeignClient(name = "ddm-support-service-file-client",
    url = "${ddm-support-service.url}/contact-us/files")
public interface ContactUsFileClient {

  /** Uploads an attachment; the returned id is referenced from the submitted request. */
  @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  UploadResponse upload(
      @RequestPart("file") MultipartFile file,
      @RequestHeader("X-Access-Token") String token);

  /** Deletes an attachment; only the user who uploaded it is allowed to. */
  @DeleteMapping("/{id}")
  void delete(
      @PathVariable("id") UUID id,
      @RequestHeader("X-Access-Token") String token);
}
