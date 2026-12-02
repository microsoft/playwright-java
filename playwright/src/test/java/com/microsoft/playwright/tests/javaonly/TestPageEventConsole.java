/*
 * Copyright (c) Microsoft Corporation.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.microsoft.playwright.tests.javaonly;

import com.microsoft.playwright.*;

import com.microsoft.playwright.fixtures.PlaywrightTest;

import static org.junit.jupiter.api.Assertions.*;

public class TestPageEventConsole {
  @PlaywrightTest
  void shouldSupportPredicate(Page page, Server server) {
    page.navigate(server.EMPTY_PAGE);
    ConsoleMessage message = page.waitForConsoleMessage(
      new Page.WaitForConsoleMessageOptions().setPredicate(m -> "info".equals(m.type())),
      () -> {
        page.evaluate("console.log(1)");
        page.evaluate("console.info(2)");
      });
    assertEquals("2", message.text());
    assertEquals("info", message.type());
  }

}
