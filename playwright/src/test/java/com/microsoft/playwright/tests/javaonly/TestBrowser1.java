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
import org.junit.jupiter.api.Tag;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@Tag("smoke")
public class TestBrowser1 {

  @PlaywrightTest
  void shouldListContextsInCreationOrder(Browser browser) {
    List<BrowserContext> contexts = new ArrayList<>();
    for (int i = 0; i < 5; i++) {
      contexts.add(browser.newContext());
    }
    assertEquals(contexts, browser.contexts());
    contexts.remove(2).close();
    assertEquals(contexts, browser.contexts());
    for (BrowserContext context : contexts) {
      context.close();
    }
    assertEquals(0, browser.contexts().size());
  }

  @PlaywrightTest
  void shouldPropagateCloseReasonToPendingActions(Browser browser) {
    BrowserContext context = browser.newContext();
    PlaywrightException e = assertThrows(PlaywrightException.class, () -> context.waitForPage(() -> {
      browser.close(new Browser.CloseOptions().setReason("The reason."));
    }));
    assertTrue(e.getMessage().contains("The reason."), e.getMessage());
  }

}
