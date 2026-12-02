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

public class TestWaitForFunction {

  void shouldThrowOnPollingMutation() {
    // Not applicable to Java
  }

  void shouldThrowOnBadPollingValue() {
    // Not applicable in Java
  }

  @PlaywrightTest
  void shouldDisableTimeoutWhenItsSetTo0(Page page) {
    page.waitForFunction("() => {\n" +
      "  window['__counter'] = (window['__counter'] || 0) + 1;\n" +
      "  return window['__counter'] > 10;\n" +
      "}", null, new Page.WaitForFunctionOptions().setTimeout(0).setPollingInterval(10));
  }

  @PlaywrightTest
  void shouldSurviveNavigations(Page page, Server server) {
    page.navigate(server.EMPTY_PAGE);
    page.navigate(server.PREFIX + "/consolelog.html");
    page.evaluate("() => window['__done'] = true");
    page.waitForFunction("() => window['__done']");
  }


  @PlaywrightTest
  void shouldSurviveCrossProcessNavigation(Page page, Server server) {
    page.navigate(server.EMPTY_PAGE);
    page.reload();
    page.navigate(server.CROSS_PROCESS_PREFIX + "/grid.html");
    page.evaluate("() => window['__FOO'] = 1");
    JSHandle result = page.waitForFunction("window.__FOO === 1");
    assertNotNull(result);
  }
}
