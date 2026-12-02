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

public class TestDispatchEvent {

  @PlaywrightTest
  void shouldDispatchClickWhenNodeIsAddedInShadowDom(Page page, Server server) {
    page.navigate(server.EMPTY_PAGE);
    page.evaluate("() => {\n" +
      "  const div = document.createElement('div');\n" +
      "  div.attachShadow({mode: 'open'});\n" +
      "  document.body.appendChild(div);\n" +
      "}");
    page.evaluate("() => new Promise(f => setTimeout(f, 100))");
    page.evaluate("() => {\n" +
      "  const span = document.createElement('span');\n" +
      "  span.textContent = 'Hello from shadow';\n" +
      "  span.addEventListener('click', () => window['clicked'] = true);\n" +
      "  document.querySelector('div').shadowRoot.appendChild(span);\n" +
      "}");
    // TODO: do it asynchronously before evals?
    page.dispatchEvent("span", "click");
    assertEquals(true, page.evaluate("() => window['clicked']"));
  }

}
