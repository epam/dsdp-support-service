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

package com.epam.digital.data.platform.supportservice.service;

import com.epam.digital.data.platform.supportservice.api.dto.ContactUsRequest;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.util.StringUtils;
import org.springframework.web.util.HtmlUtils;

/**
 * Renders a contact request as the message body: an HTML document for email and a plain-text
 * listing for the inbox. Both carry the same fields; the identifiers are left out when not given.
 */
final class RequestMessageFormatter {

  private RequestMessageFormatter() {
  }

  /** User input is escaped and the fields are laid out in a table, the description below it. */
  static String html(String requestId, ContactUsRequest request) {
    var rows = fields(requestId, request).stream()
        .map(RequestMessageFormatter::htmlRow)
        .collect(Collectors.joining());
    var description = description(request);
    var descriptionBlock = description == null ? "" : String.join("",
        "<p><strong>Description:</strong></p><p>",
        HtmlUtils.htmlEscape(description).replace("\n", "<br>"),
        "</p>");
    return String.join("", "<html><body><table>", rows, "</table>", descriptionBlock,
        "</body></html>");
  }

  /** One {@code Label: value} line per field, the description at the end. */
  static String text(String requestId, ContactUsRequest request) {
    var lines = new ArrayList<String>();
    for (var field : fields(requestId, request)) {
      lines.add(field.label() + ": " + field.value());
    }
    var description = description(request);
    if (description != null) {
      lines.add("Description: " + description);
    }
    return String.join("\n", lines);
  }

  private static String htmlRow(Field field) {
    return String.join("", "<tr><td><strong>", field.label(), ":</strong></td><td>",
        HtmlUtils.htmlEscape(field.value()), "</td></tr>");
  }

  private static List<Field> fields(String requestId, ContactUsRequest request) {
    var fields = new ArrayList<Field>();
    fields.add(new Field("Request ID", requestId));
    fields.add(new Field("Full name", String.valueOf(request.getFullName())));
    addIfPresent(fields, "Organization ID", request.getOrganizationId());
    addIfPresent(fields, "Personal ID", request.getPersonalId());
    addIfPresent(fields, "Phone", request.getPhone());
    fields.add(new Field("Email", String.valueOf(request.getEmail())));
    return fields;
  }

  private static void addIfPresent(List<Field> fields, String label, String value) {
    if (StringUtils.hasText(value)) {
      fields.add(new Field(label, value.strip()));
    }
  }

  private static String description(ContactUsRequest request) {
    var description = request.getApplicationDescription();
    return StringUtils.hasText(description) ? description.strip() : null;
  }

  private record Field(String label, String value) {
  }
}
