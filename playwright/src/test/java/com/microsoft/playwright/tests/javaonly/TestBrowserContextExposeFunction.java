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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class TestBrowserContextExposeFunction {
  @PlaywrightTest
  void shouldThrowListenerExceptionRaisedDuringBindingCall(BrowserContext context) {
    // https://github.com/microsoft/playwright-java/issues/2009
    context.exposeBinding("add", (source, args) -> (Integer) args[0] + (Integer) args[1]);
    Page page = context.newPage();
    page.onConsoleMessage(message -> {
      throw new IllegalStateException("failure in console listener");
    });
    IllegalStateException e = assertThrows(IllegalStateException.class,
      () -> page.evaluate("() => { add(1, 2); console.log('after add'); }"));
    assertEquals("failure in console listener", e.getMessage());
  }
}
