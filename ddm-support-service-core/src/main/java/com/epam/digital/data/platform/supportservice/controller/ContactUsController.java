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

package com.epam.digital.data.platform.supportservice.controller;

import com.epam.digital.data.platform.supportservice.api.dto.ContactUsRequest;
import com.epam.digital.data.platform.supportservice.api.dto.ContactUsResponse;
import com.epam.digital.data.platform.supportservice.spi.api.SupportRequestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST API for Contact Us. Same path/contract as {@code support-service}'s {@code
 * ContactUsController} (reCAPTCHA is not replicated, see {@link ContactUsRequest}).
 *
 * <p>Endpoints:
 * <ul>
 *   <li>POST /contact-us/submit - Submit new contact request</li>
 * </ul>
 *
 * @see FileController
 */
@Slf4j
@RestController
@RequestMapping("/contact-us")
@RequiredArgsConstructor
@Tag(name = "Contact Us", description = "Contact Us API")
public class ContactUsController {

  public static final String HEADER_X_ACCESS_TOKEN = "X-Access-Token";

  private final SupportRequestService supportRequestService;

  @PostMapping("/submit")
  @Operation(
      summary = "Submit contact request",
      description = """
          Submit a new Contact Us request. The request is delivered to the support team
          by email, with the uploaded attachments.
          Authenticated users may supply the X-Access-Token header; anonymous submissions
          are allowed (omit it).
          """,
      parameters = {
          @Parameter(
              name = HEADER_X_ACCESS_TOKEN, in = ParameterIn.HEADER, required = false,
              description = "JWT bearer access token. Required for authenticated users; omit for anonymous submissions.",
              schema = @Schema(type = "string")
          )
      },
      requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
          description = "Contact form data submitted by the user",
          required = true,
          content = @Content(
              mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = ContactUsRequest.class),
              examples = @ExampleObject(value = """
                  {
                    "fullName": "Jane Smith",
                    "phone": "+12025550123",
                    "email": "jane.smith@example.com",
                    "applicationDescription": "I cannot sign in to my account after resetting my password.",
                    "attachments": [{"id": "3fa85f64-5717-4562-b3fc-2c963f66afa6"}],
                    "consent": true
                  }
                  """)
          )
      )
  )
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Contact request submitted successfully",
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = ContactUsResponse.class),
              examples = @ExampleObject(value = """
                  {"requestId":"a1b2c3d4-e5f6-7890-abcd-ef1234567890"}
                  """))),
      @ApiResponse(responseCode = "400", description = "Validation failed — required fields missing or invalid format"),
      @ApiResponse(responseCode = "500", description = "Internal Server Error")
  })
  public ContactUsResponse submitContact(
      @Valid @RequestBody ContactUsRequest request,
      @RequestHeader(value = HEADER_X_ACCESS_TOKEN, required = false) String token,
      @Parameter(hidden = true) Locale language) {
    return supportRequestService.submitContactRequest(request, token, language);
  }
}
