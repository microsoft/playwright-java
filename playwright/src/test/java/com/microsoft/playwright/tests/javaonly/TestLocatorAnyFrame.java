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
import com.microsoft.playwright.options.WaitForSelectorState;

import static org.junit.jupiter.api.Assertions.*;

public class TestLocatorAnyFrame {
  private static void routePage(Page page, String url, String body) {
    page.route("**/" + url, route -> route.fulfill(new Route.FulfillOptions().setBody(body).setContentType("text/html")));
  }

  private static void waitForAllFrames(Page page, int frameCount, String selector) {
    // Wait for all child frames to load their content, so that the search
    // deterministically sees elements in all of them.
    page.waitForCondition(() -> page.frames().size() == frameCount);
    for (Frame frame : page.frames()) {
      if (frame != page.mainFrame()) {
        frame.waitForSelector(selector, new Frame.WaitForSelectorOptions().setState(WaitForSelectorState.ATTACHED));
      }
    }
  }

  @PlaywrightTest
  void shouldFailClickWhenElementsMatchInMultipleFrames(Page page, Server server) {
    routePage(page, "empty.html", "<iframe src=\"a.html\"></iframe><iframe src=\"b.html\"></iframe>");
    routePage(page, "a.html", "<button>one</button>");
    routePage(page, "b.html", "<button>two</button>");
    page.navigate(server.EMPTY_PAGE);
    waitForAllFrames(page, 3, "button");
    PlaywrightException e = assertThrows(PlaywrightException.class,
      () -> page.frameLocator().locator("button").click(new Locator.ClickOptions().setTimeout(3000)));
    assertTrue(e.getMessage().contains("frameLocator() matched elements in multiple frames"), e.getMessage());
  }

  @PlaywrightTest
  void shouldFailClickUponStrictModeViolationInsideASingleFrame(Page page, Server server) {
    routePage(page, "empty.html", "<iframe src=\"a.html\"></iframe>");
    routePage(page, "a.html", "<button>one</button><button>two</button>");
    page.navigate(server.EMPTY_PAGE);
    waitForAllFrames(page, 2, "button");
    PlaywrightException e = assertThrows(PlaywrightException.class,
      () -> page.frameLocator().locator("button").click(new Locator.ClickOptions().setTimeout(3000)));
    assertTrue(e.getMessage().contains("strict mode violation"), e.getMessage());
  }

  @PlaywrightTest
  void shouldTimeOutOnClickWhenThereAreNoMatches(Page page, Server server) {
    routePage(page, "empty.html", "<iframe src=\"a.html\"></iframe>");
    routePage(page, "a.html", "<div>Nothing here</div>");
    page.navigate(server.EMPTY_PAGE);
    PlaywrightException e = assertThrows(PlaywrightException.class,
      () -> page.frameLocator().locator("button").click(new Locator.ClickOptions().setTimeout(1000)));
    assertTrue(e.getMessage().contains("Timeout 1000ms exceeded"), e.getMessage());
  }

}
