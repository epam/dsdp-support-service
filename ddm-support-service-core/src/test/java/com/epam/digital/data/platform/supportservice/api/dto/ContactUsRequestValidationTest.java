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

package com.epam.digital.data.platform.supportservice.api.dto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class ContactUsRequestValidationTest {

  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {"+12025550123", "+994501234567"})
  void shouldAcceptMissingEmptyOrValidPhone(String phone) {
    var request = validRequest();
    request.setPhone(phone);

    assertThat(VALIDATOR.validate(request)).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(strings = {"12025550123", "+0123456", "+12345", "+1202555012345678", "+1202abc0123", " "})
  void shouldRejectMalformedPhone(String phone) {
    var request = validRequest();
    request.setPhone(phone);

    Set<ConstraintViolation<ContactUsRequest>> violations = VALIDATOR.validate(request);

    assertThat(violations)
        .extracting(v -> v.getPropertyPath().toString(), ConstraintViolation::getMessage)
        .containsExactly(tuple("phone", "CONTACT_NUMBER_INVALID_FORMAT"));
  }

  @Test
  void shouldAcceptRequestWithoutPhoneFieldAsSentByFrontend() {
    var request = validRequest();

    assertThat(request.getPhone()).isNull();
    assertThat(VALIDATOR.validate(request)).isEmpty();
  }

  private static ContactUsRequest validRequest() {
    var request = new ContactUsRequest();
    request.setFullName("f n r");
    request.setEmail("jane@example.com");
    request.setApplicationDescription("Cannot sign in after password reset.");
    request.setConsent(true);
    return request;
  }
}
