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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.epam.digital.data.platform.integration.idm.model.IdmUser;
import com.epam.digital.data.platform.integration.idm.service.IdmService;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class KeycloakRoleMemberDirectoryTest {

  private static final int PAGE = KeycloakRoleMemberDirectory.PAGE_SIZE;

  @Mock
  private IdmService idmService;

  private static List<IdmUser> users(int from, int count) {
    return IntStream.range(from, from + count)
        .mapToObj(i -> IdmUser.builder().userName("user" + i).build()).toList();
  }

  @Test
  void shouldReturnTheUserNamesOfTheRoleMembers() {
    when(idmService.getRoleUserMembers("admin", 0, PAGE)).thenReturn(users(0, 2));

    var usernames = new KeycloakRoleMemberDirectory(idmService).findUsernames("admin");

    assertThat(usernames).containsExactly("user0", "user1");
  }

  @Test
  void shouldReadEveryPageOfMembers() {
    when(idmService.getRoleUserMembers("admin", 0, PAGE)).thenReturn(users(0, PAGE));
    when(idmService.getRoleUserMembers("admin", PAGE, PAGE)).thenReturn(users(PAGE, 3));

    var usernames = new KeycloakRoleMemberDirectory(idmService).findUsernames("admin");

    assertThat(usernames).hasSize(PAGE + 3);
    verify(idmService).getRoleUserMembers("admin", PAGE, PAGE);
  }

  @Test
  void shouldReturnNothingWhenTheRoleHasNoMembers() {
    when(idmService.getRoleUserMembers("admin", 0, PAGE)).thenReturn(List.of());

    assertThat(new KeycloakRoleMemberDirectory(idmService).findUsernames("admin")).isEmpty();
  }
}
