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

import com.epam.digital.data.platform.supportservice.spi.api.model.UploadFile;
import com.epam.digital.data.platform.supportservice.api.dto.UploadResponse;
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
import java.io.BufferedInputStream;
import java.io.IOException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * File endpoints for Contact Us attachments. Delete is allowed only for the user who uploaded the
 * file.
 */
@RestController
@RequestMapping("/contact-us/files")
@RequiredArgsConstructor
@Tag(name = "Files", description = "File upload API for Contact Us attachments")
public class FileController {

  public static final String HEADER_X_ACCESS_TOKEN = "X-Access-Token";
  public static final String FILE_PARAMETER = "file";

  private final SupportRequestService supportRequestService;

  @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  @Operation(
      summary = "Upload attachment file",
      description = """
          Uploads a file to be used as an attachment in a Contact Us request. \
          Returns file metadata including a unique ID to be referenced \
          in the `attachments` array of `POST /contact-us/submit`.
          """
  )
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "File uploaded successfully",
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = UploadResponse.class),
              examples = @ExampleObject(value = """
                  {"id":"abc123-xyz456","filename":"passport.pdf","type":"application/pdf","size":204800}
                  """))),
      @ApiResponse(responseCode = "400", description = "File validation failed. Possible causes: unsupported extension or content that does not match the extension (FILE_EXTENSION_NOT_ALLOWED), " +
        "empty file (FILE_EMPTY), file too large (FILE_SIZE_EXCEEDED), or the file could not be read (FILE_READ_ERROR).",
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              examples = @ExampleObject(value = """
                  {"traceId":"abc123","code":"400","message":"The file format is not supported.","messageKey":"FILE_EXTENSION_NOT_ALLOWED"}
                  """))),
      @ApiResponse(responseCode = "500", description = "Unexpected server error (e.g. failed to upload to Ceph or persist file metadata)")
  })
  public UploadResponse uploadFile(
      @Parameter(description = "Attachment file", required = true)
      @RequestPart(FILE_PARAMETER) MultipartFile file,
      @Parameter(
          name = HEADER_X_ACCESS_TOKEN, in = ParameterIn.HEADER, required = true,
          description = "JWT bearer access token",
          schema = @Schema(type = "string")
      )
      @RequestHeader(value = HEADER_X_ACCESS_TOKEN) String token) throws IOException {

    var documentDto = UploadFile.builder()
        .contentType(file.getContentType())
        .size(file.getSize())
        .filename(file.getOriginalFilename())
        .fileInputStream(new BufferedInputStream(file.getInputStream()))
        .id(UUID.randomUUID().toString())
        .build();
    return supportRequestService.uploadFile(documentDto, token);
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Operation(
      summary = "Delete uploaded file",
      description = """
          Deletes a previously uploaded attachment by its ID. \
          Call this endpoint if a file was uploaded but the contact request \
          was not submitted, or if the user removes an attachment before submitting. \
          Only the user who uploaded the file can delete it.
          """
  )
  @ApiResponses({
      @ApiResponse(responseCode = "204", description = "File deleted successfully"),
      @ApiResponse(responseCode = "403", description = "The token owner is not the user who uploaded the file"),
      @ApiResponse(responseCode = "500", description = "Unexpected server error")
  })
  public void deleteFile(
      @Parameter(
          name = "id", in = ParameterIn.PATH, required = true,
          description = "UUID of the file to delete, as returned by the upload endpoint",
          schema = @Schema(type = "string", format = "uuid")
      )
      @PathVariable UUID id,
      @Parameter(
          name = HEADER_X_ACCESS_TOKEN, in = ParameterIn.HEADER, required = true,
          description = "JWT bearer access token",
          schema = @Schema(type = "string")
      )
      @RequestHeader(value = HEADER_X_ACCESS_TOKEN) String token) {
    supportRequestService.deleteFile(id, token);
  }
}
