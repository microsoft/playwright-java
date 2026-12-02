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

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.microsoft.playwright.fixtures.BrowserName;
import com.microsoft.playwright.fixtures.DisabledOnBrowser;
import com.microsoft.playwright.fixtures.PlaywrightTest;
import org.junit.jupiter.api.io.TempDir;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.microsoft.playwright.Utils.assertJsonEquals;
import static com.microsoft.playwright.Utils.defaultSameSiteCookieValue;
import static com.microsoft.playwright.Utils.mapOf;
import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static com.microsoft.playwright.fixtures.BrowserName.FIREFOX;
import static com.microsoft.playwright.fixtures.BrowserName.WEBKIT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class TestBrowserContextStorageState {

  @PlaywrightTest
  void shouldCaptureLocalStorage(Page page, BrowserContext context) {
    page.route("**/*", route -> {
      route.fulfill(new Route.FulfillOptions().setBody("<html></html>"));
    });
    page.navigate("https://www.example.com");
    page.evaluate("localStorage['name1'] = 'value1';");
    page.navigate("https://www.domain.com");
    page.evaluate("localStorage['name2'] = 'value2';");
    String storageState = context.storageState();
    assertJsonEquals("{" +
      "cookies:[]," +
      "origins:[{\n" +
      "  origin: 'https://www.domain.com',\n" +
      "  localStorage: [{\n" +
      "    name: 'name2',\n" +
      "    value: 'value2'\n" +
      "  }]\n" +
      "}, {\n" +
      "  origin: 'https://www.example.com',\n" +
      "  localStorage: [{\n" +
      "    name: 'name1',\n" +
      "    value: 'value1'\n" +
      "  }]\n" +
      "}]}", new Gson().fromJson(storageState, JsonObject.class));
  }

  @PlaywrightTest
  void shouldSetLocalStorage(Browser browser) {
    String storageState = "{\n" +
      "  origins: [\n" +
      "    {\n" +
      "      origin: 'https://www.example.com',\n" +
      "      localStorage: [{\n" +
      "        name: 'name1',\n" +
      "        value: 'value1'\n" +
      "      }]\n" +
      "    }\n" +
      "  ]\n" +
      "}";
    BrowserContext context = browser.newContext(new Browser.NewContextOptions().setStorageState(storageState));
    Page page = context.newPage();
    page.route("**/*", route -> {
      route.fulfill(new Route.FulfillOptions().setBody("<html></html>"));
    });
    page.navigate("https://www.example.com");
    Object localStorage = page.evaluate("window.localStorage");
    assertEquals(mapOf("name1", "value1"), localStorage);
    context.close();
  }

  @PlaywrightTest
  void shouldRoundTripThroughTheFile(BrowserContext context, Browser browser, BrowserName browserName, @TempDir Path tempDir) throws IOException {
    Page page1 = context.newPage();
    page1.route("**/*", route -> {
      route.fulfill(new Route.FulfillOptions().setBody("<html></html>"));
    });
    page1.navigate("https://www.example.com");
    page1.evaluate("() => {\n" +
      "  localStorage['name1'] = 'value1';\n" +
      "  document.cookie = 'username=John Doe';\n" +
      "  return document.cookie;\n" +
      "}");
    Path path = tempDir.resolve("storage-state.json");
    context.storageState(new BrowserContext.StorageStateOptions().setPath(path));

    String sameSiteCamelCase = "Lax";
    switch (defaultSameSiteCookieValue(browserName)) {
      case STRICT:
        sameSiteCamelCase = "Strict";
        break;
      case LAX:
        sameSiteCamelCase = "Lax";
        break;
      case NONE:
        sameSiteCamelCase = "None";
        break;
    }

    JsonObject expected = new Gson().fromJson(
      "{\n" +
      "  'cookies':[\n" +
      "    { \n" +
      "      'name':'username',\n" +
      "      'value':'John Doe',\n" +
      "      'domain':'www.example.com',\n" +
      "      'path':'/',\n" +
      "      'expires':-1,\n" +
      "      'httpOnly':false,\n" +
      "      'secure':false,\n" +
      "      'sameSite':'" + sameSiteCamelCase + "'\n" +
      "    }],\n" +
      "  'origins':[\n" +
      "    {\n" +
      "      'origin':'https://www.example.com',\n" +
      "      'localStorage':[\n" +
      "        {\n" +
      "          'name':'name1',\n" +
      "          'value':'value1'\n" +
      "        }]\n" +
      "    }]\n" +
      "}\n", JsonObject.class);
    try (InputStreamReader reader = new InputStreamReader(new FileInputStream(path.toFile()), StandardCharsets.UTF_8)) {
      assertEquals(expected, new Gson().fromJson(reader, JsonObject.class));
    }
    BrowserContext context2 = browser.newContext(new Browser.NewContextOptions().setStorageStatePath(path));
    Page page2 = context2.newPage();
    page2.route("**/*", route -> {
      route.fulfill(new Route.FulfillOptions().setBody("<html></html>"));
    });
    page2.navigate("https://www.example.com");
    Object localStorage = page2.evaluate("window.localStorage");
    assertEquals(mapOf("name1", "value1"), localStorage);
    if (browserName != FIREFOX) {
      // TODO: fails on bots with expected: <username=John Doe> but was: <>
      Object cookie = page2.evaluate("document.cookie");
      assertEquals("username=John Doe", cookie);
    }
    context2.close();
  }

  @PlaywrightTest
  void shouldSerialiseStorageStateWithLoneSurrogates(Page page, BrowserContext context, Server server) {
    page.navigate(server.EMPTY_PAGE);
    page.evaluate("chars => window.localStorage.setItem('foo', String.fromCharCode(55934))");
    String storageState = context.storageState();
    assertJsonEquals("{" +
      "cookies:[]," +
      "origins:[{\n" +
      "  origin: 'http://localhost:" + server.PORT + "',\n" +
      "  localStorage: [{\n" +
      "    name: 'foo',\n" +
      "    value: '" + (char)55934 + "'\n" +
      "  }]\n" +
      "}]}", new Gson().fromJson(storageState, JsonObject.class));
  }

  @PlaywrightTest
  void shouldSupportIndexedDB(Page page, Browser browser, Server server) {
    page.navigate(server.PREFIX + "/to-do-notifications/index.html");

    assertThat(page.locator("#notifications")).matchesAriaSnapshot(
      "    - list:\n" +
      "      - listitem: Database initialised."
    );
    page.locator("label:has-text('Task title')").fill("Pet the cat");
    page.locator("label:has-text('Hours')").fill("1");
    page.locator("label:has-text('Mins')").fill("1");
    page.locator("text=Add Task").click();
    assertThat(page.locator("#notifications")).matchesAriaSnapshot(
      "    - list:\n" +
      "      - listitem: \"Transaction completed: database modification finished.\""
    );

    String storageState = page.context().storageState(new BrowserContext.StorageStateOptions().setIndexedDB(true));
    assertJsonEquals("{\"cookies\":[],\"origins\":[\n" +
      "  {\n" +
      "    \"origin\": \"" + server.PREFIX + "\",\n" +
      "    \"localStorage\": [],\n" +
      "    \"indexedDB\": [\n" +
      "      {\n" +
      "        \"name\": \"toDoList\",\n" +
      "        \"version\": 4,\n" +
      "        \"stores\": [\n" +
      "          {\n" +
      "            \"name\": \"toDoList\",\n" +
      "            \"autoIncrement\": false,\n" +
      "            \"keyPath\": \"taskTitle\",\n" +
      "            \"records\": [\n" +
      "              {\n" +
      "                \"valueEncoded\": {\n" +
      "                  \"id\": 1,\n" +
      "                  \"o\": [\n" +
      "                    {\"k\": \"taskTitle\", \"v\": \"Pet the cat\"},\n" +
      "                    {\"k\": \"hours\", \"v\": \"1\"},\n" +
      "                    {\"k\": \"minutes\", \"v\": \"1\"},\n" +
      "                    {\"k\": \"day\", \"v\": \"01\"},\n" +
      "                    {\"k\": \"month\", \"v\": \"January\"},\n" +
      "                    {\"k\": \"year\", \"v\": \"2025\"},\n" +
      "                    {\"k\": \"notified\", \"v\": \"no\"},\n" +
      "                    {\"k\": \"signature\", \"v\": { \"ta\": {\"b\":\"c2lnbmVkIGJ5IHNpbW9u\",\"k\":\"ui8\"}}}\n" +
      "                  ]\n" +
      "                }\n" +
      "              }\n" +
      "            ],\n" +
      "            \"indexes\": [\n" +
      "              {\n" +
      "                \"name\": \"day\",\n" +
      "                \"keyPath\": \"day\",\n" +
      "                \"multiEntry\": false,\n" +
      "                \"unique\": false\n" +
      "              },\n" +
      "              {\n" +
      "                \"name\": \"hours\",\n" +
      "                \"keyPath\": \"hours\",\n" +
      "                \"multiEntry\": false,\n" +
      "                \"unique\": false\n" +
      "              },\n" +
      "              {\n" +
      "                \"name\": \"minutes\",\n" +
      "                \"keyPath\": \"minutes\",\n" +
      "                \"multiEntry\": false,\n" +
      "                \"unique\": false\n" +
      "              },\n" +
      "              {\n" +
      "                \"name\": \"month\",\n" +
      "                \"keyPath\": \"month\",\n" +
      "                \"multiEntry\": false,\n" +
      "                \"unique\": false\n" +
      "              },\n" +
      "              {\n" +
      "                \"name\": \"notified\",\n" +
      "                \"keyPath\": \"notified\",\n" +
      "                \"multiEntry\": false,\n" +
      "                \"unique\": false\n" +
      "              },\n" +
      "              {\n" +
      "                \"name\": \"year\",\n" +
      "                \"keyPath\": \"year\",\n" +
      "                \"multiEntry\": false,\n" +
      "                \"unique\": false\n" +
      "              }\n" +
      "            ]\n" +
      "          }\n" +
      "        ]\n" +
      "      }\n" +
      "    ]\n" +
      "  }\n" +
      "]}", new Gson().fromJson(storageState, JsonObject.class));

    BrowserContext context = browser.newContext(new Browser.NewContextOptions().setStorageState(storageState));
    assertEquals(storageState, context.storageState(new BrowserContext.StorageStateOptions().setIndexedDB(true)));

    Page recreatedPage = context.newPage();
    recreatedPage.navigate(server.PREFIX + "/to-do-notifications/index.html");
    assertThat(recreatedPage.locator("#task-list")).matchesAriaSnapshot("\n" +
      "    - list:\n" +
      "      - listitem:\n" +
      "        - text: /Pet the cat/\n");
    assertEquals("{\"cookies\":[],\"origins\":[]}", context.storageState(
      new BrowserContext.StorageStateOptions().setIndexedDB(false)));
  }

  @PlaywrightTest
  void setStorageStateShouldHandleMissingFile(BrowserContext context, @TempDir Path tempDir) {
    Path file = tempDir.resolve("does-not-exist.json");
    PlaywrightException e = org.junit.jupiter.api.Assertions.assertThrows(
      PlaywrightException.class, () -> context.setStorageState(file));
    assertTrue(e.getMessage().contains("Failed to read storage state from file"), e.getMessage());
  }

  @PlaywrightTest
  @DisabledOnBrowser(value = WEBKIT, reason = "OPFS is unavailable in non-persistent WebKit contexts")
  void shouldRoundTripOPFS(Page page, BrowserContext context, Browser browser, Server server, @TempDir Path tempDir) throws IOException {
    page.navigate(server.EMPTY_PAGE);
    page.evaluate("async () => {\n" +
      "  const root = await navigator.storage.getDirectory();\n" +
      "  const nested = await root.getDirectoryHandle('nested', { create: true });\n" +
      "  await nested.getDirectoryHandle('empty', { create: true });\n" +
      "  const binary = await nested.getFileHandle('data.bin', { create: true });\n" +
      "  const binaryWritable = await binary.createWritable();\n" +
      "  await binaryWritable.write(new Uint8Array([0, 1, 2, 255]));\n" +
      "  await binaryWritable.close();\n" +
      "  const text = await root.getFileHandle('hello.txt', { create: true });\n" +
      "  const textWritable = await text.createWritable();\n" +
      "  await textWritable.write('Hello, world!');\n" +
      "  await textWritable.close();\n" +
      "}");

    assertJsonEquals("{\"cookies\":[],\"origins\":[]}", JsonParser.parseString(context.storageState()));

    Path path = tempDir.resolve("storage-state.json");
    String storageState = context.storageState(new BrowserContext.StorageStateOptions().setPath(path).setOpfs(true));
    String expected = "{\"cookies\":[],\"origins\":[{\n" +
      "  \"origin\": \"" + server.PREFIX + "\",\n" +
      "  \"localStorage\": [],\n" +
      "  \"opfs\": [\n" +
      "    { \"path\": \"hello.txt\", \"type\": \"file\", \"base64\": \"SGVsbG8sIHdvcmxkIQ==\" },\n" +
      "    { \"path\": \"nested\", \"type\": \"directory\" },\n" +
      "    { \"path\": \"nested/data.bin\", \"type\": \"file\", \"base64\": \"AAEC/w==\" },\n" +
      "    { \"path\": \"nested/empty\", \"type\": \"directory\" }\n" +
      "  ]\n" +
      "}]}";
    assertJsonEquals(expected, JsonParser.parseString(storageState));
    assertJsonEquals(expected, JsonParser.parseString(new String(Files.readAllBytes(path), StandardCharsets.UTF_8)));
    assertJsonEquals(expected, JsonParser.parseString(context.request().storageState(new APIRequestContext.StorageStateOptions().setOpfs(true))));

    try (BrowserContext context2 = browser.newContext(new Browser.NewContextOptions().setStorageStatePath(path))) {
      checkOPFSContext(server, context2, expected);
    }

    try (BrowserContext context3 = browser.newContext()) {
      Page page3 = context3.newPage();
      page3.navigate(server.EMPTY_PAGE);
      page3.evaluate("async () => {\n" +
        "  const root = await navigator.storage.getDirectory();\n" +
        "  await root.getFileHandle('stale.txt', { create: true });\n" +
        "}");
      context3.setStorageState(path);
      checkOPFSContext(server, context3, expected);
    }
  }

  private void checkOPFSContext(Server server, BrowserContext context, String expectedStorageState) {
    assertJsonEquals(expectedStorageState, JsonParser.parseString(context.storageState(new BrowserContext.StorageStateOptions().setOpfs(true))));
    Page checkPage = context.newPage();
    checkPage.navigate(server.EMPTY_PAGE);
    Object result = checkPage.evaluate("async () => {\n" +
      "  const root = await navigator.storage.getDirectory();\n" +
      "  const hello = await (await root.getFileHandle('hello.txt')).getFile();\n" +
      "  const nested = await root.getDirectoryHandle('nested');\n" +
      "  const data = await (await nested.getFileHandle('data.bin')).getFile();\n" +
      "  const empty = await nested.getDirectoryHandle('empty');\n" +
      "  const emptyEntries = [];\n" +
      "  for await (const name of empty.keys())\n" +
      "    emptyEntries.push(name);\n" +
      "  return {\n" +
      "    text: await hello.text(),\n" +
      "    bytes: [...new Uint8Array(await data.arrayBuffer())],\n" +
      "    empty: emptyEntries,\n" +
      "  };\n" +
      "}");
    assertJsonEquals("{\"text\":\"Hello, world!\",\"bytes\":[0,1,2,255],\"empty\":[]}", result);
  }
}
