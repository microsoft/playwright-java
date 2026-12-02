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

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

public class TestLocatorAssertions2 {
  @PlaywrightTest
  void isAttachedEventually(Page page) {
    page.setContent("<div></div>");
    Locator locator = page.locator("span");
    page.evalOnSelector("div", "div => setTimeout(() => {\n" +
      "      div.innerHTML = '<span>Hello</span>'\n" +
      "    }, 100)");
    assertThat(locator).isAttached();
  }

  @PlaywrightTest
  void isAttachedEventuallyWithNot(Page page) {
    page.setContent("<div><span>Hello</span></div>");
    Locator locator = page.locator("span");
    page.evalOnSelector("div", "div => setTimeout(() => {\n" +
      "      div.textContent = '';\n" +
      "    }, 0)");
    assertThat(locator).not().isAttached();
  }

  @PlaywrightTest
  public void toHaveRole(Page page) {
    page.setContent("<div role=\"button\">Button!</div>");

    assertThat(page.locator("div")).hasRole(AriaRole.BUTTON);
    assertThat(page.locator("div")).not().hasRole(AriaRole.CHECKBOX);
  }

}
