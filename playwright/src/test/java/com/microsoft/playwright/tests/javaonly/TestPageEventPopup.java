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

public class TestPageEventPopup {
  @PlaywrightTest
  void shouldWorkWithClickingTarget_blank(Page page, Server server) {
    page.navigate(server.EMPTY_PAGE);
    page.setContent("<a target=_blank rel='opener' href='/one-style.html'>yo</a>");
    Page popup = page.waitForPopup(() -> page.click("a"));
    assertEquals(false, page.evaluate("() => !!window.opener"));
    assertEquals(true, popup.evaluate("() => !!window.opener"));
    assertEquals(popup, popup.mainFrame().page());
  }
}
