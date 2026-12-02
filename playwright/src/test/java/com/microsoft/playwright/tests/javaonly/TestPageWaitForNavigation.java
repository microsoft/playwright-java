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
import com.microsoft.playwright.fixtures.PlaywrightTest;

import java.util.List;
import java.util.regex.Pattern;

import static com.microsoft.playwright.fixtures.BrowserName.WEBKIT;
import static org.junit.jupiter.api.Assertions.*;

public class TestPageWaitForNavigation {

  // Skipped in sync API.
  void shouldWorkWithBothDomcontentloadedAndLoad() {
  }

  private boolean checkSSLErrorMessage(String exceptionMessage, List<String> possibleErrorMessages) {
    return possibleErrorMessages.stream().anyMatch(exceptionMessage::contains);
  }

  @PlaywrightTest
  void shouldWorkWhenSubframeIssuesWindowStop(Page page, Server server, BrowserName browserName) {
    server.setRoute("/frames/style.css", exchange -> {});
    boolean[] frameWindowStopCalled = {false};
    page.onFrameAttached(frame -> {
      page.onFrameNavigated(frame1 -> {
        if (frame.equals(frame1)) {
          frame.evaluate("window.stop()");
          frameWindowStopCalled[0] = true;
        }
      });
    });
    try {
      page.navigate(server.PREFIX + "/frames/one-frame.html", new Page.NavigateOptions().setTimeout(2000));
    } catch (TimeoutError e) {
      assertTrue(browserName == WEBKIT); // Chromium and Firefox issue load event in this case.
    }
    assertTrue(frameWindowStopCalled[0]);
  }

  @PlaywrightTest
  void shouldThrowOnInvalidUrlMatcherTypeInPage(Page page) {
    PlaywrightException e = assertThrows(PlaywrightException.class, () -> {
      Page.WaitForNavigationOptions options = new Page.WaitForNavigationOptions();
      options.url = new Object();
      page.waitForNavigation(options, () -> {});
    });
    assertTrue(e.getMessage().contains("Url must be String, Pattern or Predicate<String>"));
  }

  @PlaywrightTest
  void shouldThrowOnInvalidUrlMatcherTypeInFrame(Page page, Server server) {
    page.navigate(server.PREFIX + "/frames/one-frame.html");
    Frame frame = page.frames().get(1);
    PlaywrightException e = assertThrows(PlaywrightException.class, () -> {
      Frame.WaitForNavigationOptions options = new Frame.WaitForNavigationOptions();
      options.url = new Object();
      frame.waitForNavigation(options, () -> {});
    });
    assertTrue(e.getMessage().contains("Url must be String, Pattern or Predicate<String>"));
  }
}
