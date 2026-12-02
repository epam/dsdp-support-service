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

package com.epam.digital.data.platform.supportservice.spi.api;

/**
 * A file attached to a role-broadcast message. The content is held in memory so the same
 * attachment can be delivered to every recipient.
 *
 * @param fileName decoded, human-readable file name.
 * @param contentType MIME type, {@code application/octet-stream} if unknown.
 * @param content file bytes.
 */
public record MessageAttachment(String fileName, String contentType, byte[] content) {
}
