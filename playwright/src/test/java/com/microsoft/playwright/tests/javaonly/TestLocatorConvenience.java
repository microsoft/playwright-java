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

import com.microsoft.playwright.fixtures.BrowserName;
import com.microsoft.playwright.fixtures.Env;
import com.microsoft.playwright.fixtures.PlaywrightTest;

import static org.junit.jupiter.api.Assertions.*;

public class TestLocatorConvenience {
  @PlaywrightTest
  void descriptionShouldHandleSpecialCharacters(Page page) {
    page.setContent("<div>Hello</div>");
    Locator locator = page.locator("div").describe("título 😊");
    assertEquals("título 😊", locator.description());
  }

  @PlaywrightTest
  void descriptionShouldReturnLastDescriptionForMultipleCalls(Page page) {
    page.setContent("<div>Hello</div>");
    Locator locator = page.locator("div").describe("first").describe("second");
    assertEquals("second", locator.description());
  }

  @PlaywrightTest
  void toStringShouldReturnFormattedLocator(Page page) {
    page.setContent("<div>Hello</div>");
    Locator locator = page.locator("div");
    assertEquals("locator(\"div\")", locator.toString());
  }

  @PlaywrightTest
  void toStringShouldNotThrowWhenTheConnectionIsClosed(BrowserName browserName) {
    Locator locator;
    Locator described;
    try (Playwright playwright = Playwright.create();
         Browser browser = browserName.browserType(playwright).launch(Env.launchOptions());
         Page page = browser.newPage()) {
      locator = page.locator("div");
      described = page.locator("div").describe("my div");
      assertEquals("locator(\"div\")", locator.toString());
    }
    assertEquals("Locator@div", locator.toString());
    assertEquals("my div", described.toString());
  }

  @PlaywrightTest
  void shouldHaveANicePreview(Page page, Server server) {
    page.navigate(server.PREFIX + "/dom.html");
    Locator outer = page.locator("#outer");
    Locator inner = outer.locator("#inner");
    Locator check = page.locator("#check");
    JSHandle text = inner.evaluateHandle("e => e.firstChild");
    page.evaluate("() => 1");  // Give them a chance to calculate the preview.
    assertEquals("locator(\"#outer\")", outer.toString());
    assertEquals("locator(\"#outer\").locator(\"#inner\")", inner.toString());
    assertEquals("JSHandle@#text=Text,↵more text", text.toString());
    assertEquals("locator(\"#check\")", check.toString());
  }
}
