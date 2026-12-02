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

import com.epam.digital.data.platform.supportservice.api.dto.ContactUsRequest;
import com.epam.digital.data.platform.supportservice.api.dto.ContactUsResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

/**
 * Feign REST client for Contact Us requests. The service address is taken from the {@code
 * ddm-support-service.url} property.
 */
@FeignClient(name = "ddm-support-service-contact-us-client",
    url = "${ddm-support-service.url}/contact-us")
public interface ContactUsClient {

  /**
   * Submits a Contact Us request.
   *
   * @param token optional JWT of the caller; omit it for an anonymous request.
   * @param language optional {@code Accept-Language} value.
   */
  @PostMapping("/submit")
  ContactUsResponse submit(
      @RequestBody ContactUsRequest request,
      @RequestHeader(value = "X-Access-Token", required = false) String token,
      @RequestHeader(value = "Accept-Language", required = false) String language);
}
