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

package com.microsoft.playwright.tests.library.webkit;

import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.fixtures.BrowserName;
import com.microsoft.playwright.fixtures.EnabledOnBrowser;
import com.microsoft.playwright.fixtures.Env;
import com.microsoft.playwright.fixtures.Fixture;
import com.microsoft.playwright.fixtures.LaunchPersistent;
import com.microsoft.playwright.fixtures.PlaywrightTest;
import com.microsoft.playwright.fixtures.Scope;
import com.microsoft.playwright.options.AriaRole;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.Parameter;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.provider.ValueSource;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static com.microsoft.playwright.fixtures.Utils.mapOf;

/** Port of tests/library/webkit/launcher.spec.ts. */
@EnabledOnBrowser(BrowserName.WEBKIT)
public class TestLauncher {
  @Fixture(scope = Scope.WORKER)
  static BrowserType.LaunchOptions launchOptions() {
    return Env.launchOptions().setWebkitSettings(mapOf("TabsToLinks", true));
  }

  @Nested
  @ParameterizedClass
  @ValueSource(booleans = {true, false})
  class TabsToLinks {
    @Parameter
    boolean tabsToLinks;

    @PlaywrightTest
    @DisplayName("BT-109 should ${tabsToLinks ? 'include' : 'skip'} links when tabbing on the initial page of a persistent context")
    void shouldIncludeOrSkipLinksWhenTabbingOnTheInitialPageOfAPersistentContext(LaunchPersistent launchPersistent) {
      Page page = launchPersistent.launch(new BrowserType.LaunchPersistentContextOptions().setWebkitSettings(mapOf("TabsToLinks", tabsToLinks))).page;
      page.setContent("<input><a href=\"#\">Link</a><input>");
      page.getByRole(AriaRole.TEXTBOX).first().focus();
      page.keyboard().press("Tab");
      assertThat(tabsToLinks ? page.getByRole(AriaRole.LINK) : page.getByRole(AriaRole.TEXTBOX).last()).isFocused();
    }
  }

  @PlaywrightTest
  @DisplayName("BT-110 should tab through buttons and links when the browser opts in")
  void shouldTabThroughButtonsAndLinksWhenTheBrowserOptsIn(Page page) {
    checkTabFocus(page);
  }

  private static void checkTabFocus(Page page) {
    page.setContent("<button>First</button><button>Second</button><a href=\"#\">Link</a>\n" +
      "<script>document.addEventListener('keydown', event => {\n" +
      "  if (event.key === 'Tab') document.body.dataset.tabAltKey = String(event.altKey);\n" +
      "});</script>");
    Locator first = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("First"));
    Locator second = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Second"));
    Locator link = page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Link"));
    first.focus();
    page.keyboard().press("Tab");
    assertThat(second).isFocused();
    assertThat(page.locator("body")).hasAttribute("data-tab-alt-key", "false");
    page.keyboard().press("Tab");
    assertThat(link).isFocused();
    page.keyboard().press("Shift+Tab");
    assertThat(second).isFocused();
  }
}
