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

package com.microsoft.playwright.tests.page;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.fixtures.PlaywrightTest;
import com.microsoft.playwright.fixtures.TestServer;
import com.microsoft.playwright.options.AriaSnapshotMode;
import org.junit.jupiter.api.DisplayName;

import java.util.function.Predicate;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static com.microsoft.playwright.fixtures.Utils.mapOf;
import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Port of tests/page/page-aria-snapshot-json.spec.ts. */
public class TestPageAriaSnapshotJson {
  private static JsonObject findNode(JsonArray nodes, Predicate<JsonObject> predicate) {
    for (JsonElement node : nodes) {
      if (node.isJsonPrimitive()) {
        continue;
      }
      JsonObject object = node.getAsJsonObject();
      if (predicate.test(object)) {
        return object;
      }
      JsonObject result = findNode(object.has("children") ? object.getAsJsonArray("children") : new JsonArray(), predicate);
      if (result != null) {
        return result;
      }
    }
    return null;
  }

  @PlaywrightTest
  @DisplayName("AR-096 should snapshot roles, names and text")
  void shouldSnapshotRolesNamesAndText(Page page, TestServer server) {
    page.setContent("\n" +
      "    <h1>title</h1>\n" +
      "    <ul aria-label=\"my list\">\n" +
      "      <li>one</li>\n" +
      "      <li>two</li>\n" +
      "    </ul>\n" +
      "  ");
    assertEquals(new Gson().toJsonTree(asList(
      mapOf("role", "heading", "name", "title", "level", 1),
      mapOf("role", "list", "name", "my list", "children", asList(
        mapOf("role", "listitem", "text", "one"),
        mapOf("role", "listitem", "text", "two"))))), JsonParser.parseString(page.ariaSnapshotJSON()));
    server.setRoute("/snapshot.svg", (req, res) -> {
      res.setHeader("Content-Type", "image/svg+xml");
      res.end("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"400\" height=\"200\"><text x=\"10\" y=\"30\">hello</text></svg>");
    });
    page.navigate(server.PREFIX + "/snapshot.svg");
    assertNull(page.evaluate("() => document.body"));
    assertEquals(new Gson().toJsonTree(asList(mapOf("role", "img", "text", "hello"))),
      JsonParser.parseString(page.ariaSnapshotJSON(new Page.AriaSnapshotJSONOptions().setTimeout(2000))));
    assertEquals(page.locator(":root").ariaSnapshot(new Locator.AriaSnapshotOptions().setMode(AriaSnapshotMode.AI)),
      page.ariaSnapshot(new Page.AriaSnapshotOptions().setMode(AriaSnapshotMode.AI).setTimeout(2000)));
  }

  @PlaywrightTest
  @DisplayName("AR-097 should snapshot flags as properties")
  void shouldSnapshotFlagsAsProperties(Page page) {
    page.setContent("\n" +
      "    <input type=\"checkbox\" title=\"Check\" checked required>\n" +
      "    <button disabled aria-required=\"true\">Click</button>\n" +
      "    <input type=\"email\" aria-label=\"Email\" required aria-required=\"false\">\n" +
      "    <textarea aria-label=\"Notes\" required></textarea>\n" +
      "    <select aria-label=\"Country\" required></select>\n" +
      "    <div role=\"textbox\" aria-label=\"Custom\" aria-required=\"TrUe\"></div>\n" +
      "    <input aria-label=\"Optional\" aria-required=\"false\">\n" +
      "  ");
    assertEquals(new Gson().toJsonTree(asList(
      mapOf("role", "checkbox", "name", "Check", "checked", true, "required", true),
      mapOf("role", "button", "name", "Click", "disabled", true),
      mapOf("role", "textbox", "name", "Email", "required", true),
      mapOf("role", "textbox", "name", "Notes", "required", true),
      mapOf("role", "combobox", "name", "Country", "required", true),
      mapOf("role", "textbox", "name", "Custom", "required", true),
      mapOf("role", "textbox", "name", "Optional"))), JsonParser.parseString(page.ariaSnapshotJSON()));
    assertEquals("- checkbox \"Check\" [checked] [required]\n" +
      "- button \"Click\" [disabled]\n" +
      "- textbox \"Email\" [required]\n" +
      "- textbox \"Notes\" [required]\n" +
      "- combobox \"Country\" [required]\n" +
      "- textbox \"Custom\" [required]\n" +
      "- textbox \"Optional\"", page.locator("body").ariaSnapshot());
    assertThat(page).matchesAriaSnapshot("\n" +
      "    - textbox \"Email\" [required]\n" +
      "    - textbox \"Custom\" [required=true]\n" +
      "    - textbox \"Optional\" [required=false]\n" +
      "  ");
    assertThat(page).not().matchesAriaSnapshot("- textbox \"Email\" [required=false]");
    assertThat(page).not().matchesAriaSnapshot("- textbox \"Optional\" [required]");
  }

  @PlaywrightTest
  @DisplayName("AR-098 should snapshot link url and textbox value")
  void shouldSnapshotLinkUrlAndTextboxValue(Page page) {
    page.setContent("\n" +
      "    <a href=\"https://example.com/\">Link</a>\n" +
      "    <input title=\"Input\" value=\"hello\">\n" +
      "  ");
    assertEquals(new Gson().toJsonTree(asList(
      mapOf("role", "link", "name", "Link", "url", "https://example.com/"),
      mapOf("role", "textbox", "name", "Input", "text", "hello"))), JsonParser.parseString(page.ariaSnapshotJSON()));
  }

  @PlaywrightTest
  @DisplayName("AR-099 should snapshot text fragments in children")
  void shouldSnapshotTextFragmentsInChildren(Page page) {
    page.setContent("<p>Hello <a href=\"/link\">world</a> again</p>");
    assertEquals(new Gson().toJsonTree(asList(mapOf("role", "paragraph", "children", asList(
      "Hello", mapOf("role", "link", "name", "world", "url", "/link"), "again")))),
      JsonParser.parseString(page.ariaSnapshotJSON()));
  }

  @PlaywrightTest
  @DisplayName("AR-100 should snapshot top-level text fragments as text nodes")
  void shouldSnapshotTopLevelTextFragmentsAsTextNodes(Page page) {
    page.setContent("Hello <button>One</button> again");
    assertEquals(new Gson().toJsonTree(asList(
      mapOf("role", "text", "text", "Hello"), mapOf("role", "button", "name", "One"),
      mapOf("role", "text", "text", "again"))), JsonParser.parseString(page.ariaSnapshotJSON()));
  }

  @PlaywrightTest
  @DisplayName("AR-101 should generate refs in ai mode")
  void shouldGenerateRefsInAiMode(Page page) {
    page.setContent("\n" +
      "    <button>One</button>\n" +
      "    <button>Two</button>\n" +
      "  ");
    assertEquals(new Gson().toJsonTree(asList(mapOf("role", "generic", "active", true, "ref", "e1", "children", asList(
      mapOf("role", "button", "name", "One", "ref", "e2"), mapOf("role", "button", "name", "Two", "ref", "e3"))))),
      JsonParser.parseString(page.ariaSnapshotJSON(new Page.AriaSnapshotJSONOptions().setMode(AriaSnapshotMode.AI))));
    assertThat(page.getByRef("e2")).hasText("One");
  }

  @PlaywrightTest
  @DisplayName("AR-102 should mark clickable elements with cursor in ai mode")
  void shouldMarkClickableElementsWithCursorInAiMode(Page page) {
    page.setContent("<button style=\"cursor: pointer\">One</button>");
    JsonArray json = JsonParser.parseString(page.ariaSnapshotJSON(new Page.AriaSnapshotJSONOptions().setMode(AriaSnapshotMode.AI))).getAsJsonArray();
    JsonObject button = findNode(json, node -> "button".equals(node.get("role").getAsString()));
    assertEquals("pointer", button.get("cursor").getAsString());
  }

  @PlaywrightTest
  @DisplayName("AR-103 should snapshot iframes in ai mode")
  void shouldSnapshotIframesInAiMode(Page page, TestServer server) {
    server.setRoute("/outer.html", (req, res) -> {
      res.setHeader("Content-Type", "text/html");
      res.end("\n" +
        "      <button style=\"position:absolute;left:10px;top:15px;width:80px;height:20px\">In frame</button>\n" +
        "      <iframe style=\"position:absolute;left:30px;top:40px;width:200px;height:100px;border:3px solid;padding:9px\"\n" +
        "        src=\"" + server.CROSS_PROCESS_PREFIX + "/inner.html\"></iframe>\n" +
        "    ");
    });
    server.setRoute("/inner.html", (req, res) -> {
      res.setHeader("Content-Type", "text/html");
      res.end("<button style=\"position:absolute;left:8px;top:8px;width:80px;height:20px\" onclick=\"this.textContent='Clicked'\">Nested</button>");
    });
    page.setContent("\n" +
      "    <h1>Hello</h1>\n" +
      "    <iframe style=\"position:absolute;left:400px;top:200px;width:300px;height:200px;border:5px solid;padding:7px\"\n" +
      "      src=\"" + server.PREFIX + "/outer.html\"></iframe>\n" +
      "  ");
    JsonArray json = JsonParser.parseString(page.ariaSnapshotJSON(new Page.AriaSnapshotJSONOptions().setMode(AriaSnapshotMode.AI).setBoxes(true))).getAsJsonArray();
    JsonObject iframe = findNode(json, node -> "iframe".equals(node.get("role").getAsString()));
    assertNotNull(iframe.get("ref"));
    JsonObject button = findNode(iframe.getAsJsonArray("children"), node -> "button".equals(node.get("role").getAsString()));
    assertEquals("In frame", button.get("name").getAsString());
    assertTrue(button.get("ref").getAsString().matches("^f\\d+e\\d+$"));
    assertEquals(new Gson().toJsonTree(mapOf("x", 422, "y", 227, "width", 80, "height", 20)), button.get("box"));
    JsonObject nested = findNode(iframe.getAsJsonArray("children"), node -> node.has("name") && "Nested".equals(node.get("name").getAsString()));
    assertEquals(new Gson().toJsonTree(mapOf("x", 462, "y", 272, "width", 80, "height", 20)), nested.get("box"));
    JsonArray aiLocatorSnapshot = JsonParser.parseString(page.getByRef(nested.get("ref").getAsString())
      .ariaSnapshotJSON(new Locator.AriaSnapshotJSONOptions().setMode(AriaSnapshotMode.AI).setBoxes(true))).getAsJsonArray();
    assertEquals(nested.get("box"), findNode(aiLocatorSnapshot, node -> "button".equals(node.get("role").getAsString())).get("box"));
    JsonArray locatorSnapshot = JsonParser.parseString(page.getByRef(nested.get("ref").getAsString())
      .ariaSnapshotJSON(new Locator.AriaSnapshotJSONOptions().setBoxes(true))).getAsJsonArray();
    assertEquals(nested.get("box"), findNode(locatorSnapshot, node -> "button".equals(node.get("role").getAsString())).get("box"));
    JsonObject box = nested.getAsJsonObject("box");
    page.mouse().click(box.get("x").getAsDouble() + box.get("width").getAsDouble() / 2,
      box.get("y").getAsDouble() + box.get("height").getAsDouble() / 2);
    assertThat(page.frameLocator("iframe").frameLocator("iframe").getByRole(com.microsoft.playwright.options.AriaRole.BUTTON)).hasText("Clicked");
  }

  @PlaywrightTest
  @DisplayName("AR-180 should snapshot boxes when the frame has no bounding box")
  void shouldSnapshotBoxesWhenTheFrameHasNoBoundingBox(Page page) {
    page.setContent("<iframe srcdoc=\"<button style='position:absolute;left:10px;top:15px;width:80px;height:20px'>In frame</button>\"></iframe>");
    Locator button = page.frameLocator("iframe").locator("button");
    assertThat(button).hasCount(1);
    page.locator("iframe").evaluate("iframe => iframe.style.display = 'none'");
    assertNull(page.locator("iframe").boundingBox());
    for (AriaSnapshotMode mode : asList(AriaSnapshotMode.DEFAULT, AriaSnapshotMode.AI)) {
      JsonElement withoutBoxes = JsonParser.parseString(button.ariaSnapshotJSON(new Locator.AriaSnapshotJSONOptions().setMode(mode)));
      JsonArray json = JsonParser.parseString(button.ariaSnapshotJSON(new Locator.AriaSnapshotJSONOptions().setMode(mode).setBoxes(true).setTimeout(2000))).getAsJsonArray();
      JsonArray nodes = json.deepCopy();
      for (JsonElement node : nodes) {
        node.getAsJsonObject().remove("box");
      }
      assertEquals(withoutBoxes, nodes);
      if (json.size() > 0) {
        assertEquals(new Gson().toJsonTree(mapOf("x", 10, "y", 15, "width", 80, "height", 20)), json.get(0).getAsJsonObject().get("box"));
      }
    }
  }

  @PlaywrightTest
  @DisplayName("AR-104 should limit depth")
  void shouldLimitDepth(Page page) {
    page.setContent("<ul><li><button>One</button></li></ul>");
    assertEquals(new Gson().toJsonTree(asList(mapOf("role", "list", "children", asList(mapOf("role", "listitem"))))),
      JsonParser.parseString(page.ariaSnapshotJSON(new Page.AriaSnapshotJSONOptions().setDepth(1))));
  }

  @PlaywrightTest
  @DisplayName("AR-105 should include boxes when requested")
  void shouldIncludeBoxesWhenRequested(Page page) {
    page.setContent("<button>One</button>");
    JsonArray json = JsonParser.parseString(page.ariaSnapshotJSON(new Page.AriaSnapshotJSONOptions().setBoxes(true))).getAsJsonArray();
    JsonObject button = findNode(json, node -> "button".equals(node.get("role").getAsString()));
    JsonObject box = button.getAsJsonObject("box");
    for (String property : asList("x", "y", "width", "height")) {
      assertTrue(box.get(property).getAsJsonPrimitive().isNumber());
    }
    assertTrue(box.get("width").getAsDouble() > 0);
    assertTrue(box.get("height").getAsDouble() > 0);
  }

  @PlaywrightTest
  @DisplayName("AR-106 should snapshot a locator")
  void shouldSnapshotALocator(Page page) {
    page.setContent("\n" +
      "    <h1>title</h1>\n" +
      "    <ul>\n" +
      "      <li>one</li>\n" +
      "      <li>two</li>\n" +
      "    </ul>\n" +
      "  ");
    assertEquals(new Gson().toJsonTree(asList(mapOf("role", "list", "children", asList(
      mapOf("role", "listitem", "text", "one"), mapOf("role", "listitem", "text", "two"))))),
      JsonParser.parseString(page.locator("ul").ariaSnapshotJSON()));
  }
}
