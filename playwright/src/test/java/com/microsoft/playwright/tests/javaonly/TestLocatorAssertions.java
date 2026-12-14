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

import com.microsoft.playwright.assertions.LocatorAssertions;
import com.microsoft.playwright.fixtures.PlaywrightTest;
import org.opentest4j.AssertionFailedError;

import java.util.regex.Pattern;

import static com.microsoft.playwright.Utils.mapOf;
import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.*;

public class TestLocatorAssertions {
  @PlaywrightTest
  void containsTextWRegexCaseInsensitivePass(Page page) {
    page.setContent("<div id=node>Text   content</div>");
    Locator locator = page.locator("#node");
    assertThat(locator).containsText(Pattern.compile("text", Pattern.CASE_INSENSITIVE));
  }

  @PlaywrightTest
  void containsTextWRegexMultilinePass(Page page) {
    page.setContent("<div id=node>Text \nContent</div>");
    Locator locator = page.locator("#node");
    assertThat(locator).containsText(Pattern.compile("^Content", Pattern.MULTILINE));
  }

  @PlaywrightTest
  void containsTextWRegexDotAllPass(Page page) {
    page.setContent("<div id=node>foo\nbar</div>");
    Locator locator = page.locator("#node");
    assertThat(locator).containsText(Pattern.compile("foo.bar", Pattern.DOTALL));
  }

  @PlaywrightTest
  void containsTextWRegexFail(Page page) {
    page.setContent("<div id=node>Text   content</div>");
    Locator locator = page.locator("#node");
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).containsText(Pattern.compile("ex2"), new LocatorAssertions.ContainsTextOptions().setTimeout(1000));
    });
    assertEquals("ex2", e.getExpected().getStringRepresentation());
    assertEquals("Text   content", e.getActual().getValue());
    assertTrue(e.getMessage().contains("assertThat(locator).containsText(expected) failed"), e.getMessage());
  }

  @PlaywrightTest
  void containsTextWTextArrayPass(Page page) {
    page.setContent("<div>Text \n1</div><div>Text2</div><div>Text3</div>");
    Locator locator = page.locator("div");
    assertThat(locator).containsText(new String[] {"ext     1", "ext3"});
    // Should support ignoreCase.
    assertThat(locator).containsText(new String[] {"EXT 1", "eXt3"}, new LocatorAssertions.ContainsTextOptions().setIgnoreCase(true));
  }

  @PlaywrightTest
  void hasTextWRegexFail(Page page) {
    page.setContent("<div id=node>Text   content</div>");
    Locator locator = page.locator("#node");
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).hasText(Pattern.compile("Text 2"), new LocatorAssertions.HasTextOptions().setTimeout(1000));
    });
    assertEquals("Text 2", e.getExpected().getStringRepresentation());
    assertEquals("Text   content", e.getActual().getValue());
    assertTrue(e.getMessage().contains("assertThat(locator).hasText(expected) failed"), e.getMessage());
  }

  @PlaywrightTest
  void hasTextWTextFail(Page page) {
    page.setContent("<div id=node>Text content</div>");
    Locator locator = page.locator("#node");
    // Should normalize whitespace.
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).hasText("Text", new LocatorAssertions.HasTextOptions().setTimeout(1000));
    });
    assertEquals("Text", e.getExpected().getStringRepresentation());
    assertEquals("Text content", e.getActual().getValue());
    assertTrue(e.getMessage().contains("assertThat(locator).hasText(expected) failed"), e.getMessage());

    page.close();
    AssertionFailedError closedError = assertThrows(AssertionFailedError.class, () -> assertThat(locator).hasText("Text"));
    assertTrue(closedError.getMessage().contains("Target page, context or browser has been closed"), closedError.getMessage());
  }

  @PlaywrightTest
  void hasTextWTextArrayPass(Page page) {
    page.setContent("<div>Text    \n1</div><div>Text   2a</div>");
    Locator locator = page.locator("div");
    // Should normalize whitespace.
    assertThat(locator).hasText(new String[] {"Text  1", "Text   2a"});
    // Should support ignoreCase.
    assertThat(locator).hasText(new String[] {"tEXT 1", "TExt 2A"}, new LocatorAssertions.HasTextOptions().setIgnoreCase(true));
  }

  @PlaywrightTest
  void hasTextWTextArrayFailOnNotEmpty(Page page) {
    page.setContent("<div></div>");
    Locator locator = page.locator("p");
    // Should normalize whitespace.
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).not().hasText(new String[] {}, new LocatorAssertions.HasTextOptions().setTimeout(1000));
    });
    assertEquals("[]", e.getExpected().getStringRepresentation());
    assertEquals("[]", e.getActual().getStringRepresentation());
    assertTrue(e.getMessage().contains("assertThat(locator).not().hasText(expected) failed"), e.getMessage());
  }

  @PlaywrightTest
  void hasTextWTextArrayPassLazyPass(Page page) {
    page.setContent("<div id=div></div>");
    Locator locator = page.locator("p");
    page.evaluate("setTimeout(() => {\n" +
      "  div.innerHTML = \"<p>Text 1</p><p>Text 2</p>\";\n" +
      "}, 100);");
    // Should normalize whitespace.
    assertThat(locator).hasText(new String[] {"Text  1", "Text   2"}, new LocatorAssertions.HasTextOptions().setTimeout(1000));
  }

  @PlaywrightTest
  void hasTextWTextArrayFail(Page page) {
    page.setContent("<div>Text 1</div><div>Text 3</div>");
    Locator locator = page.locator("div");
    page.evaluate("setTimeout(() => {\n" +
      "  div.innerHTML = \"<p>Text 1</p><p>Text 2</p>\";\n" +
      "}, 100);");
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      // Should normalize whitespace.
      assertThat(locator).hasText(new String[] {"Text 1", "Text 3", "Extra"}, new LocatorAssertions.HasTextOptions().setTimeout(1000));
    });
    assertEquals("[Text 1, Text 3, Extra]", e.getExpected().getStringRepresentation());
    assertEquals("[Text 1, Text 3]", e.getActual().getStringRepresentation());
    assertTrue(e.getMessage().contains("assertThat(locator).hasText(expected) failed"), e.getMessage());
    assertTrue(e.getMessage().contains("Expected: [\"Text 1\", \"Text 3\", \"Extra\"]"), e.getMessage());
  }

  @PlaywrightTest
  void hasTextWRegExArrayPass(Page page) {
    page.setContent("<div>Text    \n1</div><div>Text   2a</div>");
    Locator locator = page.locator("div");
    // Should normalize whitespace.
    assertThat(locator).hasText(new Pattern[] {Pattern.compile( "Text    \n1"), Pattern.compile("Text   \\d+a")});
  }

  @PlaywrightTest
  void hasTextWRegExArrayFail(Page page) {
    page.setContent("<div>Text 1</div><div>Text 3</div>");
    Locator locator = page.locator("div");
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      // Should normalize whitespace.
      assertThat(locator).hasText(new Pattern[] {Pattern.compile( "Text 1"), Pattern.compile("Text   \\d"), Pattern.compile("Extra")}, new LocatorAssertions.HasTextOptions().setTimeout(1000));
    });
    assertEquals("[Text 1, Text   \\d, Extra]", e.getExpected().getStringRepresentation());
    assertEquals("[Text 1, Text 3]", e.getActual().getStringRepresentation());
    assertTrue(e.getMessage().contains("assertThat(locator).hasText(expected) failed"), e.getMessage());
  }

  @PlaywrightTest
  void hasAttributeTextFail(Page page) {
    page.setContent("<div id=node>Text content</div>");
    Locator locator = page.locator("#node");
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).hasAttribute("id", "foo", new LocatorAssertions.HasAttributeOptions().setTimeout(1000));
    });
    assertEquals("foo", e.getExpected().getStringRepresentation());
    assertEquals("node", e.getActual().getStringRepresentation());
    assertTrue(e.getMessage().contains("assertThat(locator).hasAttribute(expected) failed"), e.getMessage());
  }

  @PlaywrightTest
  void hasAttributeRegExpPass(Page page) {
    page.setContent("<div id=node>Text content</div>");
    Locator locator = page.locator("#node");
    assertThat(locator).hasAttribute("id", Pattern.compile("n..e"));
  }

  @PlaywrightTest
  void hasAttributeRegExpFail(Page page) {
    page.setContent("<div id=node>Text content</div>");
    Locator locator = page.locator("#node");
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).hasAttribute("id", Pattern.compile(".Nod.."), new LocatorAssertions.HasAttributeOptions().setTimeout(1000));
    });
    assertEquals(".Nod..", e.getExpected().getStringRepresentation());
    assertEquals("node", e.getActual().getStringRepresentation());
    assertTrue(e.getMessage().contains("assertThat(locator).hasAttribute(expected) failed"), e.getMessage());
  }

  @PlaywrightTest
  void hasClassTextFail(Page page) {
    page.setContent("<div class=\"bar baz\"></div>");
    Locator locator = page.locator("div");
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).hasClass("foo bar baz", new LocatorAssertions.HasClassOptions().setTimeout(1000));
    });
    assertEquals("foo bar baz", e.getExpected().getStringRepresentation());
    assertEquals("bar baz", e.getActual().getStringRepresentation());
    assertTrue(e.getMessage().contains("assertThat(locator).hasClass(expected) failed"), e.getMessage());
  }

  @PlaywrightTest
  void hasClassRegExpPass(Page page) {
    page.setContent("<div class=\"foo bar baz\"></div>");
    Locator locator = page.locator("div");
    assertThat(locator).hasClass(Pattern.compile("foo.* baz"));
  }

  @PlaywrightTest
  void hasClassRegExpFail(Page page) {
    page.setContent("<div class=\"bar baz\"></div>");
    Locator locator = page.locator("div");
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).hasClass(Pattern.compile("foo Z.*"), new LocatorAssertions.HasClassOptions().setTimeout(1000));
    });
    assertEquals("foo Z.*", e.getExpected().getStringRepresentation());
    assertEquals("bar baz", e.getActual().getStringRepresentation());
    assertTrue(e.getMessage().contains("assertThat(locator).hasClass(expected) failed"), e.getMessage());
  }

  @PlaywrightTest
  void hasClassTextArrayPass(Page page) {
    page.setContent("<div class=\"foo\"></div><div class=\"bar\"></div><div class=\"baz\"></div>");
    Locator locator = page.locator("div");
    assertThat(locator).hasClass(new String[] {"foo", "bar", "baz"});
  }

  @PlaywrightTest
  void hasClassTextArrayFail(Page page) {
    page.setContent("<div class=\"foo\"></div><div class=\"bar\"></div><div class=\"baz\"></div>");
    Locator locator = page.locator("div");
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).hasClass(new String[] {"foo", "bar", "missing"}, new LocatorAssertions.HasClassOptions().setTimeout(1000));
    });
    assertEquals("[foo, bar, missing]", e.getExpected().getStringRepresentation());
    assertEquals("[foo, bar, baz]", e.getActual().getStringRepresentation());
    assertTrue(e.getMessage().contains("assertThat(locator).hasClass(expected) failed"), e.getMessage());
  }

  @PlaywrightTest
  void hasClassRegExpArrayPass(Page page) {
    page.setContent("<div class=\"foo\"></div><div class=\"bar\"></div><div class=\"baz\"></div>");
    Locator locator = page.locator("div");
    assertThat(locator).hasClass(new Pattern[] {Pattern.compile("fo.*"), Pattern.compile(".ar"), Pattern.compile("baz")});
  }

  @PlaywrightTest
  void hasClassRegExpArrayFail(Page page) {
    page.setContent("<div class=\"foo\"></div><div class=\"bar\"></div><div class=\"baz\"></div>");
    Locator locator = page.locator("div");
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).hasClass(new Pattern[] {Pattern.compile("fo.*"), Pattern.compile(".ar"), Pattern.compile("baz"), Pattern.compile("extra")}, new LocatorAssertions.HasClassOptions().setTimeout(1000));
    });
    assertEquals("[fo.*, .ar, baz, extra]", e.getExpected().getStringRepresentation());
    assertEquals("[foo, bar, baz]", e.getActual().getStringRepresentation());
    assertTrue(e.getMessage().contains("assertThat(locator).hasClass(expected) failed"), e.getMessage());
  }

  @PlaywrightTest
  void hasCountFail(Page page) {
    page.setContent("<select><option>One</option><option>Two</option></select>");
    Locator locator = page.locator("option");
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).hasCount(1, new LocatorAssertions.HasCountOptions().setTimeout(1000));
    });
    assertEquals("1", e.getExpected().getStringRepresentation());
    assertEquals("2", e.getActual().getStringRepresentation());
    assertTrue(e.getMessage().contains("assertThat(locator).hasCount(expected) failed"), e.getMessage());
  }

  @PlaywrightTest
  void hasCSSFail(Page page) {
    page.setContent("<div id=node style='color: rgb(255, 0, 0)'>Text content</div>");
    Locator locator = page.locator("#node");
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).hasCSS("color", "red", new LocatorAssertions.HasCSSOptions().setTimeout(1000));
    });
    assertEquals("red", e.getExpected().getStringRepresentation());
    assertEquals("rgb(255, 0, 0)", e.getActual().getStringRepresentation());
    assertTrue(e.getMessage().contains("assertThat(locator).hasCSS(expected) failed"), e.getMessage());
  }

  @PlaywrightTest
  void hasCSSRegExPass(Page page) {
    page.setContent("<div id=node style='color: rgb(255, 0, 0)'>Text content</div>");
    Locator locator = page.locator("#node");
    assertThat(locator).hasCSS("color", Pattern.compile("rgb.*"));
  }

  @PlaywrightTest
  void hasCSSRegExFail(Page page) {
    page.setContent("<div id=node style='color: rgb(255, 0, 0)'>Text content</div>");
    Locator locator = page.locator("#node");
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).hasCSS("color", Pattern.compile("red"), new LocatorAssertions.HasCSSOptions().setTimeout(1000));
    });
    assertEquals("red", e.getExpected().getStringRepresentation());
    assertEquals("rgb(255, 0, 0)", e.getActual().getStringRepresentation());
    assertTrue(e.getMessage().contains("assertThat(locator).hasCSS(expected) failed"), e.getMessage());
  }

  @PlaywrightTest
  void hasIdFail(Page page) {
    page.setContent("<div id=node>Text content</div>");
    Locator locator = page.locator("#node");
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).hasId("foo", new LocatorAssertions.HasIdOptions().setTimeout(1000));
    });
    assertEquals("foo", e.getExpected().getStringRepresentation());
    assertEquals("node", e.getActual().getStringRepresentation());
    assertTrue(e.getMessage().contains("assertThat(locator).hasId(expected) failed"), e.getMessage());
  }

  @PlaywrightTest
  void hasJSPropertyHandlePass(Page page) {
    // https://github.com/microsoft/playwright-java/pull/2049
    page.setContent("<div id=a>hi</div>");
    JSHandle body = page.evaluateHandle("document.body");
    page.evaluate("b => { document.querySelector('#a').foo = b; }", body);
    assertThat(page.locator("#a")).hasJSProperty("foo", body);
  }

  @PlaywrightTest
  void hasJSPropertyNumberFail(Page page) {
    page.setContent("<div id=node>Text content</div>");
    Locator locator = page.locator("#node");
    page.evalOnSelector("div", "e => e.foo = 2021");
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).hasJSProperty("foo", 1, new LocatorAssertions.HasJSPropertyOptions().setTimeout(1000));
    });
    assertEquals("1", e.getExpected().getStringRepresentation());
    assertEquals("2021", e.getActual().getStringRepresentation());
    assertTrue(e.getMessage().contains("assertThat(locator).hasJSProperty(expected) failed"), e.getMessage());
  }

  @PlaywrightTest
  void hasJSPropertyObjectFail(Page page) {
    page.setContent("<div id=node>Text content</div>");
    Locator locator = page.locator("#node");
    page.evalOnSelector("div", "e => e.foo = { a: 1, b: 'string' }");
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).hasJSProperty("foo", mapOf("a", 2), new LocatorAssertions.HasJSPropertyOptions().setTimeout(1000));
    });
    assertEquals("{a=2}", e.getExpected().getStringRepresentation());
    assertEquals("{a=1, b=string}", e.getActual().getStringRepresentation());
    assertTrue(e.getMessage().contains("assertThat(locator).hasJSProperty(expected) failed"), e.getMessage());
  }

  @PlaywrightTest
  void hasJSPropertyStringFail(Page page) {
    page.setContent("<div id=node>Text content</div>");
    Locator locator = page.locator("#node");
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).hasJSProperty("id", "foo", new LocatorAssertions.HasJSPropertyOptions().setTimeout(1000));
    });
    assertEquals("foo", e.getExpected().getStringRepresentation());
    assertEquals("node", e.getActual().getStringRepresentation());
    assertTrue(e.getMessage().contains("assertThat(locator).hasJSProperty(expected) failed"), e.getMessage());
  }

  @PlaywrightTest
  void hasValueTextFail(Page page) {
    page.setContent("<input id=node></input>");
    Locator locator = page.locator("#node");
    locator.fill("Text content");
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).hasValue("Text2", new LocatorAssertions.HasValueOptions().setTimeout(1000));
    });
    assertEquals("Text2", e.getExpected().getStringRepresentation());
    assertEquals("Text content", e.getActual().getStringRepresentation());
    assertTrue(e.getMessage().contains("assertThat(locator).hasValue(expected) failed"), e.getMessage());
  }

  @PlaywrightTest
  void hasValueRegExpPassWithNot(Page page) {
    page.setContent("<input id=node></input>");
    Locator locator = page.locator("#node");
    locator.fill("Text content");
    assertThat(locator).not().hasValue(Pattern.compile("Text2"));
  }

  @PlaywrightTest
  void hasValueRegExpFail(Page page) {
    page.setContent("<input id=node></input>");
    Locator locator = page.locator("#node");
    locator.fill("Text content");
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).hasValue(Pattern.compile("Text2"), new LocatorAssertions.HasValueOptions().setTimeout(1000));
    });
    assertEquals("Text2", e.getExpected().getStringRepresentation());
    assertEquals("Text content", e.getActual().getStringRepresentation());
    assertTrue(e.getMessage().contains("assertThat(locator).hasValue(expected) failed"), e.getMessage());
  }

  @PlaywrightTest
  void hasValuesExactMatchWithText(Page page) {
    page.setContent("<select multiple>\n" +
      "              <option value=\"RR\">Red</option>\n" +
      "              <option value=\"GG\">Green</option>\n" +
      "            </select>");
    Locator locator = page.locator("select");
    locator.selectOption(new String[] {"RR", "GG"});
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).hasValues(new String[]{"R", "G"}, new LocatorAssertions.HasValuesOptions().setTimeout(1000));
    });
    assertEquals("[R, G]", e.getExpected().getStringRepresentation());
    assertEquals("[RR, GG]", e.getActual().getStringRepresentation());
    assertTrue(e.getMessage().contains("assertThat(locator).hasValues(expected) failed"), e.getMessage());
  }

  @PlaywrightTest
  void hasValuesFailsWhenItemsNotSelected(Page page) {
    page.setContent("<select multiple>\n" +
      "              <option value=\"R\">Red</option>\n" +
      "              <option value=\"G\">Green</option>\n" +
      "              <option value=\"B\">Blue</option>\n" +
      "            </select>");
    Locator locator = page.locator("select");
    locator.selectOption(new String[] {"B"}, new Locator.SelectOptionOptions().setTimeout(1000));
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).hasValues(new Pattern[]{ Pattern.compile("R"), Pattern.compile("G")});
    });
    assertEquals("[R, G]", e.getExpected().getStringRepresentation());
    assertEquals("[B]", e.getActual().getStringRepresentation());
    assertTrue(e.getMessage().contains("assertThat(locator).hasValues(expected) failed"), e.getMessage());
  }

  @PlaywrightTest
  void isCheckedFail(Page page) {
    page.setContent("<input type=checkbox></input>");
    Locator locator = page.locator("input");
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).isChecked(new LocatorAssertions.IsCheckedOptions().setTimeout(1000));
    });
    assertEquals("checked", e.getExpected().getStringRepresentation());
    assertEquals("unchecked", e.getActual().getStringRepresentation());
    assertTrue(e.getMessage().contains("assertThat(locator).isChecked() failed"), e.getMessage());
  }

  @PlaywrightTest
  void notIsCheckedFail(Page page) {
    page.setContent("<input type=checkbox checked></input>");
    Locator locator = page.locator("input");
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).not().isChecked(new LocatorAssertions.IsCheckedOptions().setTimeout(1000));
    });

    assertEquals("checked", e.getExpected().getStringRepresentation());
    assertEquals("checked", e.getActual().getStringRepresentation());
    assertTrue(e.getMessage().contains("assertThat(locator).not().isChecked() failed"), e.getMessage());
  }

  @PlaywrightTest
  void isDisabledFail(Page page) {
    page.setContent("<button>Text</button>");
    Locator locator = page.locator("button");
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).isDisabled(new LocatorAssertions.IsDisabledOptions().setTimeout(1000));
    });
    assertEquals("disabled", e.getExpected().getValue());
    assertTrue(e.getMessage().contains("assertThat(locator).isDisabled() failed"), e.getMessage());
  }

  @PlaywrightTest
  void notIsDisabledFail(Page page) {
    page.setContent("<button disabled>Text</button>");
    Locator locator = page.locator("button");
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).not().isDisabled(new LocatorAssertions.IsDisabledOptions().setTimeout(1000));
    });
    assertEquals("disabled", e.getExpected().getValue());
    assertTrue(e.getMessage().contains("assertThat(locator).not().isDisabled() failed"), e.getMessage());
  }

  @PlaywrightTest
  void isEditableFail(Page page) {
    page.setContent("<input disabled></input>");
    Locator locator = page.locator("input");
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).isEditable(new LocatorAssertions.IsEditableOptions().setTimeout(1000));
    });
    assertEquals("editable", e.getExpected().getValue());
    assertTrue(e.getMessage().contains("assertThat(locator).isEditable() failed"), e.getMessage());
  }

  @PlaywrightTest
  void isEditableFalseFail(Page page) {
    page.setContent("<input></input>");
    Locator locator = page.locator("input");
    AssertionFailedError error = assertThrows(AssertionFailedError.class,
      () -> assertThat(locator).isEditable(new LocatorAssertions.IsEditableOptions().setEditable(false).setTimeout(1000)));
    assertTrue(error.getMessage().contains("assertThat(locator).isEditable({ editable: false }) failed"), error.getMessage());
  }

  @PlaywrightTest
  void notIsEditableFail(Page page) {
    page.setContent("<input></input>");
    Locator locator = page.locator("input");
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).not().isEditable(new LocatorAssertions.IsEditableOptions().setTimeout(1000));
    });
    assertEquals("editable", e.getExpected().getValue());
    assertTrue(e.getMessage().contains("assertThat(locator).not().isEditable() failed"), e.getMessage());
  }

  @PlaywrightTest
  void isEmptyFail(Page page) {
    page.setContent("<input value=text></input>");
    Locator locator = page.locator("input");
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).isEmpty(new LocatorAssertions.IsEmptyOptions().setTimeout(1000));
    });
    assertEquals("empty", e.getExpected().getValue());
    assertTrue(e.getMessage().contains("assertThat(locator).isEmpty() failed"), e.getMessage());
  }

  @PlaywrightTest
  void notIsEmptyFail(Page page) {
    page.setContent("<input></input>");
    Locator locator = page.locator("input");
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).not().isEmpty(new LocatorAssertions.IsEmptyOptions().setTimeout(1000));
    });
    assertEquals("empty", e.getExpected().getValue());
    assertTrue(e.getMessage().contains("assertThat(locator).not().isEmpty() failed"), e.getMessage());
  }

  @PlaywrightTest
  void isEnabledFail(Page page) {
    page.setContent("<button disabled>Text</button>");
    Locator locator = page.locator("button");
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).isEnabled(new LocatorAssertions.IsEnabledOptions().setTimeout(1000));
    });
    assertEquals("enabled", e.getExpected().getValue());
    assertTrue(e.getMessage().contains("assertThat(locator).isEnabled() failed"), e.getMessage());
  }

  @PlaywrightTest
  void notIsEnabledFail(Page page) {
    page.setContent("<button>Text</button>");
    Locator locator = page.locator("button");
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).not().isEnabled(new LocatorAssertions.IsEnabledOptions().setTimeout(1000));
    });
    assertEquals("enabled", e.getExpected().getValue());
    assertTrue(e.getMessage().contains("assertThat(locator).not().isEnabled() failed"), e.getMessage());
  }

  @PlaywrightTest
  void isEnabledFalseFail(Page page) {
    page.setContent("<button>Text</button>");
    Locator locator = page.locator("button");
    AssertionFailedError error = assertThrows(AssertionFailedError.class,
      () -> assertThat(locator).isEnabled(new LocatorAssertions.IsEnabledOptions().setEnabled(false).setTimeout(1000)));
    assertTrue(error.getMessage().contains("assertThat(locator).isEnabled({ enabled: false }) failed"), error.getMessage());
  }

  @PlaywrightTest
  void isEnabledEventually(Page page) {
    page.setContent("<button disabled>Text</button>");
    Locator locator = page.locator("button");
    locator.evaluate("e => setTimeout(() => {\n" +
      "  e.removeAttribute('disabled');\n" +
      "}, 500);\n");
    assertThat(locator).isEnabled();
  }

  @PlaywrightTest
  void isEnabledEventuallyWithNot(Page page) {
    page.setContent("<button>Text</button>");
    Locator locator = page.locator("button");
    locator.evaluate("e => setTimeout(() => {\n" +
      "  e.setAttribute('disabled', '');\n" +
      "}, 500);\n");
    assertThat(locator).not().isEnabled();
  }

  @PlaywrightTest
  void isFocusedFail(Page page) {
    page.setContent("<input></input>");
    Locator locator = page.locator("input");
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).isFocused(new LocatorAssertions.IsFocusedOptions().setTimeout(1000));
    });
    assertEquals("focused", e.getExpected().getValue());
    assertTrue(e.getMessage().contains("assertThat(locator).isFocused() failed"), e.getMessage());
  }

  @PlaywrightTest
  void notIsFocusedFail(Page page) {
    page.setContent("<input></input>");
    Locator locator = page.locator("input");
    locator.focus();
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).not().isFocused(new LocatorAssertions.IsFocusedOptions().setTimeout(1000));
    });
    assertEquals("focused", e.getExpected().getValue());
    assertTrue(e.getMessage().contains("assertThat(locator).not().isFocused() failed"), e.getMessage());
  }

  @PlaywrightTest
  void isHiddenFail(Page page) {
    page.setContent("<button></button>");
    Locator locator = page.locator("button");
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).isHidden(new LocatorAssertions.IsHiddenOptions().setTimeout(1000));
    });
    assertEquals("hidden", e.getExpected().getValue());
    assertTrue(e.getMessage().contains("assertThat(locator).isHidden() failed"), e.getMessage());
  }

  @PlaywrightTest
  void notIsHiddenFail(Page page) {
    page.setContent("<button style='display: none'></button>");
    Locator locator = page.locator("button");
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).not().isHidden(new LocatorAssertions.IsHiddenOptions().setTimeout(1000));
    });
    assertEquals("hidden", e.getExpected().getValue());
    assertTrue(e.getMessage().contains("assertThat(locator).not().isHidden() failed"), e.getMessage());
  }

  @PlaywrightTest
  void isVisibleFail(Page page) {
    page.setContent("<input style='display: none'></input>");
    Locator locator = page.locator("input");
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).isVisible(new LocatorAssertions.IsVisibleOptions().setTimeout(1000));
    });
    assertEquals("visible", e.getExpected().getValue());
    assertTrue(e.getMessage().contains("assertThat(locator).isVisible() failed"), e.getMessage());
  }

  @PlaywrightTest
  void isVisibleFalseFail(Page page) {
    page.setContent("<input></input>");
    Locator locator = page.locator("input");
    AssertionFailedError error = assertThrows(AssertionFailedError.class,
      () -> assertThat(locator).isVisible(new LocatorAssertions.IsVisibleOptions().setVisible(false).setTimeout(1000)));
    assertTrue(error.getMessage().contains("assertThat(locator).isVisible({ visible: false }) failed"), error.getMessage());
  }

  @PlaywrightTest
  void notIsVisibleFail(Page page) {
    page.setContent("<input></input>");
    Locator locator = page.locator("input");
    AssertionFailedError e = assertThrows(AssertionFailedError.class, () -> {
      assertThat(locator).not().isVisible(new LocatorAssertions.IsVisibleOptions().setTimeout(1000));
    });
    assertEquals("visible", e.getExpected().getValue());
    assertTrue(e.getMessage().contains("assertThat(locator).not().isVisible() failed"), e.getMessage());
  }

  @PlaywrightTest
  void isVisibleEventually(Page page) {
    page.setContent("<div></div>");
    Locator locator = page.locator("span");
    page.evalOnSelector("div", "div => setTimeout(() => {\n" +
      "      div.innerHTML = '<span>Hello</span>';\n" +
      "    }, 10);");
    assertThat(locator).isVisible();
  }

  @PlaywrightTest
  void isVisibleEventuallyWithNot(Page page) {
    page.setContent("<div><span>Hello</span></div>");
    Locator locator = page.locator("span");
    page.evalOnSelector("span", "span => setTimeout(() => {\n" +
      "      span.textContent = '';\n" +
      "    }, 10);");
    assertThat(locator).not().isVisible();
  }

  @PlaywrightTest
  void containsClassPass(Page page) {
    page.setContent("<div class='foo bar baz'></div>");
    Locator locator = page.locator("div");
    assertThat(locator).containsClass("");
    assertThat(locator).containsClass("bar");
    assertThat(locator).containsClass("baz bar");
    assertThat(locator).containsClass("  bar   foo ");
    assertThat(locator).not().containsClass("  baz not-matching");
  }

  @PlaywrightTest
  void containsClassPassWithSvgs(Page page) {
    page.setContent("<svg class='c1 c2' role='img' xmlns='http://www.w3.org/2000/svg' viewBox='0 0 512 512'></svg>");
    assertThat(page.locator("svg")).containsClass("c1");
    assertThat(page.locator("svg")).containsClass("c2 c1");
  }

  @PlaywrightTest
  void containsClassPassWithArray(Page page) {
    page.setContent("<div class='foo'></div><div class='hello bar'></div><div class='baz'></div>");
    Locator locator = page.locator("div");
    assertThat(locator).containsClass(asList("foo", "hello", "baz"));
    assertThat(locator).not().hasClass(new String[]{"not-there", "hello", "baz"}); // Class not there
    assertThat(locator).not().hasClass(new String[]{"foo", "hello"}); // length mismatch
  }
}
