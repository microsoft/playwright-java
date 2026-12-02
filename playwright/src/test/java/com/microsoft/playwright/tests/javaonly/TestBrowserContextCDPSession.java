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
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.microsoft.playwright.fixtures.EnabledOnBrowser;
import com.microsoft.playwright.fixtures.PlaywrightTest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static com.microsoft.playwright.fixtures.BrowserName.CHROMIUM;
import static org.junit.jupiter.api.Assertions.*;

@EnabledOnBrowser(value = CHROMIUM, reason = "Chrome Devtools Protocol supported by chromium only")
public class TestBrowserContextCDPSession {

  @PlaywrightTest
  void shouldWork(Page page) {
    CDPSession cdpSession = page.context().newCDPSession(page);
    cdpSession.send("Runtime.enable");

    JsonObject params = new JsonObject();
    params.addProperty("expression", "window.foo = 'bar'");
    cdpSession.send("Runtime.evaluate", params);

    Object foo = page.evaluate("window['foo']");
    assertEquals("bar", foo);
  }

  @PlaywrightTest
  void shouldRespectTimeoutOption(Page page) {
    CDPSession cdpSession = page.context().newCDPSession(page);
    JsonObject params = new JsonObject();
    params.addProperty("expression", "1 + 2");
    params.addProperty("returnByValue", true);
    JsonObject response = cdpSession.send("Runtime.evaluate", params, new CDPSession.SendOptions().setTimeout(5000));
    assertEquals(3, response.getAsJsonObject("result").get("value").getAsInt());

    JsonObject pending = new JsonObject();
    pending.addProperty("expression", "new Promise(() => {})");
    pending.addProperty("awaitPromise", true);
    TimeoutError error = assertThrows(TimeoutError.class,
      () -> cdpSession.send("Runtime.evaluate", pending, new CDPSession.SendOptions().setTimeout(500)));
    assertTrue(error.getMessage().contains("Timeout 500ms exceeded"), error.getMessage());
  }

  @PlaywrightTest
  void shouldSendEvents(Page page, Server server) {
    CDPSession cdpSession = page.context().newCDPSession(page);
    cdpSession.send("Network.enable");

    List<JsonElement> events = new ArrayList<>();
    cdpSession.on("Network.requestWillBeSent", (JsonObject jsonObject) -> {
      // Only register main request, ignore favicon requests.
      if ("Document".equals(jsonObject.get("type").getAsString())) {
        events.add(jsonObject);
      }
    });
    page.navigate(server.EMPTY_PAGE);

    assertEquals(1, events.size());
  }

  @PlaywrightTest
  void shouldDetachSession(Page page) {
    CDPSession cdpSession = page.context().newCDPSession(page);
    cdpSession.send("Runtime.enable");

    JsonObject params = new JsonObject();
    params.addProperty("expression", "1 + 2");
    params.addProperty("returnByValue", true);

    JsonElement evaluateResult = cdpSession.send("Runtime.evaluate", params);
    assertEquals(3, evaluateResult.getAsJsonObject().getAsJsonObject("result").get("value").getAsInt());

    cdpSession.detach();

    PlaywrightException exception = assertThrows(PlaywrightException.class, () -> {
      cdpSession.send("Runtime.evaluate", params);
    });
    assertTrue(exception.getMessage().contains("Target page, context or browser has been closed"));
  }

  @PlaywrightTest
  void shouldThrowNiceErrors(Page page) {
    CDPSession cdpSession = page.context().newCDPSession(page);

    PlaywrightException exception = assertThrows(PlaywrightException.class, () -> {
      cdpSession.send("ThisCommand.DoesNotExist");
    });
    assertTrue(exception.getMessage().contains("'ThisCommand.DoesNotExist' wasn't found"));
  }

  @PlaywrightTest
  void shouldWorkWithMainFrame(Page page) {
    CDPSession cdpSession = page.context().newCDPSession(page.mainFrame());
    JsonObject params = new JsonObject();
    params.addProperty("expression", "window.foo = 'bar'");
    cdpSession.send("Runtime.evaluate", params);

    Object foo = page.evaluate("window['foo']");
    assertEquals("bar", foo);
  }

  @PlaywrightTest
  void shouldThrowIfTargetIsPartOfMain(Page page, Server server) {
    page.navigate(server.PREFIX + "/frames/one-frame.html");
    assertEquals(server.PREFIX + "/frames/one-frame.html", page.frames().get(0).url());
    assertEquals(server.PREFIX + "/frames/frame.html", page.frames().get(1).url());

    PlaywrightException exception = assertThrows(PlaywrightException.class, () -> {
      page.context().newCDPSession(page.frames().get(1));
    });
    assertTrue(exception.getMessage().contains("This frame does not have a separate CDP session, it is a part of the parent frame's session"));
  }

  @PlaywrightTest
  void shouldNotBreakPageClose(Browser browser) {
    BrowserContext context = browser.newContext();
    Page page = context.newPage();
    CDPSession session = page.context().newCDPSession(page);
    session.detach();
    page.close();
    context.close();
  }

  @PlaywrightTest
  void shouldDetachWhenPageCloses(Browser browser) {
    BrowserContext context = browser.newContext();
    Page page = context.newPage();
    CDPSession session = page.context().newCDPSession(page);
    page.close();

    // Like the upstream test, only check that detach fails — the error depends on
    // whether the session detached before or after the page closed.
    assertThrows(PlaywrightException.class, session::detach);
    context.close();
  }

  @PlaywrightTest
  void shouldAddMultipleEventListeners(Page page, Server server) {
    CDPSession cdpSession = page.context().newCDPSession(page);
    cdpSession.send("Network.enable");

    List<JsonObject> events = new ArrayList<>();
    Consumer<JsonObject> listener1 = (JsonObject jsonObject) -> {
      // Only register main request, ignore favicon requests.
      if ("Document".equals(jsonObject.get("type").getAsString())) {
        events.add(jsonObject);
      }
    };
    cdpSession.on("Network.requestWillBeSent", listener1);
    cdpSession.on("Network.requestWillBeSent", listener1);

    page.navigate(server.EMPTY_PAGE);
    assertEquals(2, events.size());
  }

  @PlaywrightTest
  void shouldEmitEventForEachCDPEvent(Page page, Server server) {
    CDPSession client = page.context().newCDPSession(page);
    client.send("Network.enable");
    List<JsonObject> events = new ArrayList<>();
    client.on("event", events::add);
    page.navigate(server.EMPTY_PAGE);
    assertTrue(events.size() > 0);
    JsonObject requestEvent = null;
    for (JsonObject e : events) {
      if ("Network.requestWillBeSent".equals(e.get("method").getAsString())) {
        requestEvent = e;
        break;
      }
    }
    assertNotNull(requestEvent);
    assertEquals(server.EMPTY_PAGE,
      requestEvent.getAsJsonObject("params").getAsJsonObject("request").get("url").getAsString());
  }

  @PlaywrightTest
  void shouldRemoveEventListeners(Page page, Server server) {
    CDPSession cdpSession = page.context().newCDPSession(page);
    cdpSession.send("Network.enable");

    List<JsonObject> events = new ArrayList<>();
    Consumer<JsonObject> listener1 = (JsonObject jsonObject) -> {
      // Only register main request, ignore favicon requests.
      if ("Document".equals(jsonObject.get("type").getAsString())) {
        events.add(jsonObject);
      }
    };
    Consumer<JsonObject> listener2 = listener1::accept;
    cdpSession.on("Network.requestWillBeSent", listener1);
    cdpSession.on("Network.requestWillBeSent", listener2);

    page.navigate(server.EMPTY_PAGE);
    assertEquals(2, events.size());

    cdpSession.off("Network.requestWillBeSent", listener1);
    events.clear();

    page.navigate(server.EMPTY_PAGE);
    assertEquals(1, events.size(), new Gson().toJson(events));
  }
}
