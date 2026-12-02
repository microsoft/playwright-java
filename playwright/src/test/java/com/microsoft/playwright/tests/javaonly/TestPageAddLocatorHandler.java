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
import com.microsoft.playwright.options.AriaRole;

import static org.junit.jupiter.api.Assertions.*;

public class TestPageAddLocatorHandler {
  @PlaywrightTest
  void shouldThrowWhenPageCloses(Page page, Server server) {
    page.navigate(server.PREFIX + "/input/handle-locator.html");

    page.addLocatorHandler(page.getByText("This interstitial covers the button"), locator -> {
      page.close();
    });

    page.locator("#aside").hover();
    page.evaluate("() => {\n" +
      "    window.clicked = 0;\n" +
      "    window.setupAnnoyingInterstitial('mouseover', 1);\n" +
      "  }");
    PlaywrightException e = assertThrows(PlaywrightException.class, () -> page.locator("#target").click());
    assertTrue(e.getMessage().contains("Target page, context or browser has been closed"), e.getMessage());
  }

  @PlaywrightTest
  public void shouldWaitForHiddenByDefault2(Browser browser, Server server) {
    Page page = browser.newPage();
    page.navigate(server.PREFIX + "/input/handle-locator.html");

    int[] called = {0};
    page.addLocatorHandler(page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("close")), button -> {
      ++called[0];
    });

    page.locator("#aside").hover();
    page.evaluate("() => {" +
      "window.clicked = 0;" +
      "window.setupAnnoyingInterstitial('hide', 1);" +
      "}");

    PlaywrightException e = assertThrows(PlaywrightException.class, () -> page.locator("#target").click(new Locator.ClickOptions().setTimeout(3_000)));
    assertEquals(0, (int) page.evaluate("window.clicked"));
    assertTrue(page.locator("#interstitial").isVisible());
    assertEquals(1, called[0]);
    assertTrue(e.getMessage().contains("locator handler has finished, waiting for getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName(\"close\")) to be hidden"), e.getMessage());
  }

}
