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

package com.epam.digital.data.platform.supportservice.service.impl;

import com.epam.digital.data.platform.integration.idm.model.IdmUser;
import com.epam.digital.data.platform.integration.idm.service.IdmService;
import com.epam.digital.data.platform.supportservice.service.RoleMemberDirectory;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;

/** {@link RoleMemberDirectory} backed by the members of a Keycloak realm role. */
@RequiredArgsConstructor
public class KeycloakRoleMemberDirectory implements RoleMemberDirectory {

  static final int PAGE_SIZE = 100;

  private final IdmService idmService;

  @Override
  public List<String> findUsernames(String role) {
    var usernames = new ArrayList<String>();
    List<IdmUser> page;
    var offset = 0;
    do {
      page = idmService.getRoleUserMembers(role, offset, PAGE_SIZE);
      page.forEach(user -> usernames.add(user.getUserName()));
      offset += PAGE_SIZE;
    } while (page.size() == PAGE_SIZE);
    return usernames;
  }
}
