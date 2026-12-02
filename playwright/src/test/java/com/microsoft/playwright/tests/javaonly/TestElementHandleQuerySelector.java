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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static com.microsoft.playwright.options.LoadState.DOMCONTENTLOADED;
import static org.junit.jupiter.api.Assertions.*;

public class TestElementHandleQuerySelector {
  @PlaywrightTest
  void shouldQueryExistingElement(Page page, Server server) {
    page.navigate(server.PREFIX + "/playground.html");
    page.setContent("<html><body><div class=\"second\"><div class=\"inner\">A</div></div></body></html>");
    ElementHandle html = page.querySelector("html");
    ElementHandle second = html.querySelector(".second");
    ElementHandle inner = second.querySelector(".inner");
    String content = (String) page.evaluate("e => e.textContent", inner);
    assertEquals( "A", content);
  }

  @PlaywrightTest
  void shouldReturnNullForNonExistingElement(Page page) {
    page.setContent("<html><body><div class=\"second\"><div class=\"inner\">B</div></div></body></html>");
    ElementHandle html = page.querySelector("html");
    ElementHandle second = html.querySelector(".third");
    assertNull(second);
  }

  @PlaywrightTest
  void shouldWorkForAdoptedElements(Page page, Server server) {
    page.navigate(server.EMPTY_PAGE);
    Page popup = page.waitForPopup(() -> page.evaluate(
      "url => window['__popup'] = window.open(url)", server.EMPTY_PAGE));
    // Test JSHandle
    JSHandle divHandle = page.evaluateHandle("() => {\n" +
      "    const div = document.createElement('div');\n" +
      "    document.body.appendChild(div);\n" +
      "    const span = document.createElement('span');\n" +
      "    span.textContent = 'hello';\n" +
      "    div.appendChild(span);\n" +
      "    return div;" +
      "}");
    assertNotNull(divHandle.asElement().querySelector("span"));
    assertEquals("hello", divHandle.asElement().querySelector("span").evaluate( "e => e.textContent"));
    // Test Popup
    popup.waitForLoadState(DOMCONTENTLOADED);
    page.evaluate("() => {\n" +
      "    const div = document.querySelector('div');\n" +
      "    window['__popup'].document.body.appendChild(div);\n" +
      "  }");
    assertNotNull(divHandle.asElement().querySelector("span"));
    assertEquals("hello", divHandle.asElement().querySelector("span").evaluate( "e => e.textContent"));
    assertNotNull(popup.querySelector("span"));
    assertEquals("hello", popup.querySelector("span").evaluate("e => e.textContent"));
  }

  @PlaywrightTest
  void shouldQueryExistingElements(Page page) {
    page.setContent("<html><body><div>A</div><br/><div>B</div></body></html>");
    ElementHandle html = page.querySelector("html");
    List<ElementHandle> elements = html.querySelectorAll("div");
    assertEquals(2, elements.size());
    List<String> result = new ArrayList<>();
    elements.stream().forEach(element -> result.add((String) page.evaluate("e => e.textContent", element)));
    assertTrue(Arrays.asList("A", "B").equals(result));
  }

  @PlaywrightTest
  void shouldReturnEmptyArrayForNonExistingElement(Page page) {
    page.setContent("<html><body><span>A</span><br/><span>B</span></body></html>");
    ElementHandle html = page.querySelector("html");
    List<ElementHandle> elements = html.querySelectorAll("div");
    assertEquals(0, elements.size());
  }

  @PlaywrightTest
  void xpathShouldQueryExistingElement(Page page, Server server) {
    page.navigate(server.PREFIX + "/playground.html");
    page.setContent("<html><body><div class=\"second\"><div class=\"inner\">A</div></div></body></html>");
    ElementHandle html = page.querySelector("html");
    List<ElementHandle> second = html.querySelectorAll("xpath=./body/div[contains(@class, 'second')]");
    List<ElementHandle> inner = second.get(0).querySelectorAll("xpath=./div[contains(@class, 'inner')]");
    String content = (String) page.evaluate("e => e.textContent", inner.get(0));
    assertEquals("A", content);
  }

  @PlaywrightTest
  void xpathShouldReturnNullForNonExistingElement(Page page) {
    page.setContent("<html><body><div class=\"second\"><div class=\"inner\">B</div></div></body></html>");
    ElementHandle html = page.querySelector("html");
    List<ElementHandle> second = html.querySelectorAll("xpath=/div[contains(@class, 'third')]");
    assertTrue(second.isEmpty());
  }
}
