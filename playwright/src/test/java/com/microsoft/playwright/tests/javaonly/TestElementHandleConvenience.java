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

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;

public class TestElementHandleConvenience {
  @PlaywrightTest
  void shouldHaveANicePreview(Page page, Server server) {
    page.navigate(server.PREFIX + "/dom.html");
    ElementHandle outer = page.querySelector("#outer");
    ElementHandle inner = page.querySelector("#inner");
    ElementHandle check = page.querySelector("#check");
    JSHandle text = inner.evaluateHandle("e => e.firstChild");
    page.evaluate("() => 1");  // Give them a chance to calculate the preview.
    assertEquals("JSHandle@<div id=\"outer\" name=\"value\">…</div>", outer.toString());
    assertEquals("JSHandle@<div id=\"inner\">Text,↵more text</div>", inner.toString());
    assertEquals("JSHandle@#text=Text,↵more text", text.toString());
    assertEquals("JSHandle@<input checked id=\"check\" foo=\"bar\"\" type=\"checkbox\"/>", check.toString());
  }

  @PlaywrightTest
  void shouldHaveANicePreviewForNonAsciiAttributesChildren(Page page, BrowserContext context, Server server) {
    page.navigate(server.EMPTY_PAGE);
    String text = String.join("", Collections.nCopies(100, "😛"));
    page.setContent("<div title='" + text + "'>" + text + "</div>");
    ElementHandle handle = page.querySelector("div");
    context.waitForCondition(() -> "JSHandle@<div title=\"😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛\">😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛…</div>"
        .equals(handle.toString()), new BrowserContext.WaitForConditionOptions().setTimeout(5_000));
    assertEquals("JSHandle@<div title=\"😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛\">😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛😛…</div>", handle.toString());
  }

  @PlaywrightTest
  void getAttributeShouldWork(Page page, Server server) {
    page.navigate(server.PREFIX + "/dom.html");
    ElementHandle handle = page.querySelector("#outer");
    assertEquals("value", handle.getAttribute("name"));
    assertNull(handle.getAttribute("foo"));
    assertEquals("value", page.getAttribute("#outer", "name"));
    assertNull(page.getAttribute("#outer", "foo"));
  }

  @PlaywrightTest
  void inputValueShouldWork(Page page, Server server) {
    page.navigate(server.PREFIX + "/dom.html");

    page.fill("#textarea", "text value");
    assertEquals("text value", page.inputValue("#textarea"));

    page.fill("#input", "input value");
    assertEquals("input value", page.inputValue("#input"));
    ElementHandle handle = page.querySelector("#input");
    assertEquals("input value", handle.inputValue());

    PlaywrightException e = assertThrows(PlaywrightException.class, () -> page.inputValue("#inner"));
    assertTrue(e.getMessage().contains("Node is not an <input>, <textarea> or <select> element"), e.getMessage());

    ElementHandle handle2 = page.querySelector("#inner");
    e = assertThrows(PlaywrightException.class, () -> handle2.inputValue());
    assertTrue(e.getMessage().contains("Node is not an <input>, <textarea> or <select> element"), e.getMessage());
  }

  @PlaywrightTest
  void innerHTMLShouldWork(Page page, Server server) {
    page.navigate(server.PREFIX + "/dom.html");
    ElementHandle handle = page.querySelector("#outer");
    assertEquals("<div id=\"inner\">Text,\nmore text</div>", handle.innerHTML());
    assertEquals("<div id=\"inner\">Text,\nmore text</div>", page.innerHTML("#outer"));
  }

  @PlaywrightTest
  void innerTextShouldWork(Page page, Server server) {
    page.navigate(server.PREFIX + "/dom.html");
    ElementHandle handle = page.querySelector("#inner");
    assertEquals("Text, more text", handle.innerText());
    assertEquals("Text, more text", page.innerText("#inner"));
  }

  @PlaywrightTest
  void innerTextShouldThrow(Page page) {
    page.setContent("<svg>text</svg>");
    PlaywrightException e = assertThrows(PlaywrightException.class, () -> page.innerText("svg"));
    assertTrue(e.getMessage().contains("Node is not an HTMLElement"), e.getMessage());
    ElementHandle handle = page.querySelector("svg");
    e = assertThrows(PlaywrightException.class, () -> handle.innerText());
    assertTrue(e.getMessage().contains("Node is not an HTMLElement"), e.getMessage());
  }

  @PlaywrightTest
  void textContentShouldWork(Page page, Server server) {
    page.navigate(server.PREFIX + "/dom.html");
    ElementHandle handle = page.querySelector("#inner");
    assertEquals("Text,\nmore text", handle.textContent());
    assertEquals("Text,\nmore text", page.textContent("#inner"));
  }

  @PlaywrightTest
  void textContentShouldBeAtomic(Page page, Playwright playwright) {
    String createDummySelector = "{\n" +
      "  query(root, selector) {\n" +
      "    const result = root.querySelector(selector);\n" +
      "    if (result)\n" +
      "      Promise.resolve().then(() => result.textContent = 'modified');\n" +
      "    return result;\n" +
      "  },\n" +
      "  queryAll(root, selector) {\n" +
      "    const result = Array.from(root.querySelectorAll(selector));\n" +
      "    for (const e of result)\n" +
      "      Promise.resolve().then(() => e.textContent = 'modified');\n" +
      "    return result;\n" +
      "  }\n" +
      "}\n";
    playwright.selectors().register("textContent", createDummySelector);
    page.setContent("<div>Hello</div>");
    String tc = page.textContent("textContent=div");
    assertEquals("Hello", tc);
    assertEquals("modified", page.evaluate("() => document.querySelector('div').textContent"));
  }

  @PlaywrightTest
  void innerTextShouldBeAtomic(Page page, Playwright playwright) {
    String createDummySelector = "{\n" +
      "  query(root, selector) {\n" +
      "    const result = root.querySelector(selector);\n" +
      "    if (result)\n" +
      "      Promise.resolve().then(() => result.textContent = 'modified');\n" +
      "    return result;\n" +
      "  },\n" +
      "  queryAll(root, selector) {\n" +
      "    const result = Array.from(root.querySelectorAll(selector));\n" +
      "    for (const e of result)\n" +
      "      Promise.resolve().then(() => e.textContent = 'modified');\n" +
      "    return result;\n" +
      "  }\n" +
      "}\n";
    playwright.selectors().register("innerText", createDummySelector);
    page.setContent("<div>Hello</div>");
    String tc = page.innerText("innerText=div");
    assertEquals("Hello", tc);
    assertEquals("modified", page.evaluate("() => document.querySelector('div').innerText"));
  }

  @PlaywrightTest
  void innerHTMLShouldBeAtomic(Page page, Playwright playwright) {
    String createDummySelector = "{\n" +
      "  query(root, selector) {\n" +
      "    const result = root.querySelector(selector);\n" +
      "    if (result)\n" +
      "      Promise.resolve().then(() => result.textContent = 'modified');\n" +
      "    return result;\n" +
      "  },\n" +
      "  queryAll(root, selector) {\n" +
      "    const result = Array.from(root.querySelectorAll(selector));\n" +
      "    for (const e of result)\n" +
      "      Promise.resolve().then(() => e.textContent = 'modified');\n" +
      "    return result;\n" +
      "  }\n" +
      "}\n";
    playwright.selectors().register("innerHTML", createDummySelector);
    page.setContent("<div>Hello<span>world</span></div>");
    String tc = page.innerHTML("innerHTML=div");
    assertEquals("Hello<span>world</span>", tc);
    assertEquals("modified", page.evaluate("() => document.querySelector('div').innerHTML"));
  }

  @PlaywrightTest
  void getAttributeShouldBeAtomic(Page page, Playwright playwright) {
    String createDummySelector = "{\n" +
      "  query(root, selector) {\n" +
      "    const result = root.querySelector(selector);\n" +
      "    if (result)\n" +
      "      Promise.resolve().then(() => result.setAttribute('foo', 'modified'));\n" +
      "    return result;\n" +
      "  },\n" +
      "  queryAll(root, selector) {\n" +
      "    const result = Array.from(root.querySelectorAll(selector));\n" +
      "    for (const e of result)\n" +
      "      Promise.resolve().then(() => e.setAttribute('foo', 'modified'));\n" +
      "    return result;\n" +
      "  }\n" +
      "}\n";
    playwright.selectors().register("getAttribute", createDummySelector);
    page.setContent("<div foo=hello></div>");
    String tc = page.getAttribute("getAttribute=div", "foo");
    assertEquals("hello", tc);
    assertEquals("modified", page.evaluate("() => document.querySelector('div').getAttribute('foo')"));
  }

  @PlaywrightTest
  void isVisibleAndIsHiddenShouldWork(Page page) {
    page.setContent("<div>Hi</div><span></span>");
    ElementHandle div = page.querySelector("div");
    assertTrue(div.isVisible());
    assertFalse(div.isHidden());
    assertTrue(page.isVisible("div"));
    assertFalse(page.isHidden("div"));
    ElementHandle span = page.querySelector("span");
    assertFalse(span.isVisible());
    assertTrue(span.isHidden());
    assertFalse(page.isVisible("span"));
    assertTrue(page.isHidden("span"));
  }

  @PlaywrightTest
  void isEnabledAndIsDisabledShouldWork(Page page) {
    page.setContent(" <button disabled>button1</button>\n" +
      "<button>button2</button>\n" +
      "<div>div</div>");
    ElementHandle div = page.querySelector("div");
    assertTrue(div.isEnabled());
    assertFalse(div.isDisabled());
    assertTrue(page.isEnabled("div"));
    assertFalse(page.isDisabled("div"));
    ElementHandle button1 = page.querySelector(":text('button1')");
    assertFalse(button1.isEnabled());
    assertTrue(button1.isDisabled());
    assertFalse(page.isEnabled(":text('button1')"));
    assertTrue(page.isDisabled(":text('button1')"));
    ElementHandle button2 = page.querySelector(":text('button2')");
    assertTrue(button2.isEnabled());
    assertFalse(button2.isDisabled());
    assertTrue(page.isEnabled(":text('button2')"));
    assertFalse(page.isDisabled(":text('button2')"));
  }

  @PlaywrightTest
  void isEditableShouldWork(Page page) {
    page.setContent("<input id=input1 disabled><textarea></textarea><input id=input2>");
    page.evalOnSelector("textarea", "t => t.readOnly = true");
    ElementHandle input1 = page.querySelector("#input1");
    assertFalse(input1.isEditable());
    assertFalse(page.isEditable("#input1"));
    ElementHandle input2 = page.querySelector("#input2");
    assertTrue(input2.isEditable());
    assertTrue(page.isEditable("#input2"));
    ElementHandle textarea = page.querySelector("textarea");
    assertFalse(textarea.isEditable());
    assertFalse(page.isEditable("textarea"));
  }

  @PlaywrightTest
  void isCheckedShouldWork(Page page) {
    page.setContent("<input type='checkbox' checked><div>Not a checkbox</div>");
    ElementHandle handle = page.querySelector("input");
    assertTrue(handle.isChecked());
    assertTrue(page.isChecked("input"));
    handle.evaluate("input => input.checked = false");
    assertFalse(handle.isChecked());
    assertFalse(page.isChecked("input"));
    PlaywrightException e = assertThrows(PlaywrightException.class, () -> page.isChecked("div"));
    assertTrue(e.getMessage().contains("Not a checkbox or radio button"));
  }
}
