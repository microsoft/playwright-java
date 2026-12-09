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
import com.microsoft.playwright.fixtures.EnabledOnBrowser;
import com.microsoft.playwright.fixtures.PlaywrightTest;
import com.microsoft.playwright.options.CDPEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static com.microsoft.playwright.fixtures.BrowserName.CHROMIUM;
import static org.junit.jupiter.api.Assertions.*;

@EnabledOnBrowser(value = CHROMIUM, reason = "Chrome Devtools Protocol supported by chromium only")
public class TestBrowserContextCDPSession {

  @PlaywrightTest
  void shouldSupportTypedEventHandlersAlongsideRawHandlers(Page page) {
    CDPSession session = page.context().newCDPSession(page);
    session.send("Runtime.enable");
    List<CDPEvent> events = new ArrayList<>();
    List<JsonObject> rawEvents = new ArrayList<>();
    Consumer<CDPEvent> listener = events::add;
    session.onEvent(listener);
    session.on("event", rawEvents::add);

    page.evaluate("console.log('typed event')");
    CDPEvent event = events.stream()
      .filter(e -> "Runtime.consoleAPICalled".equals(e.method))
      .findFirst().orElseThrow(AssertionError::new);
    assertEquals("typed event", event.params.getAsJsonArray("args").get(0).getAsJsonObject().get("value").getAsString());
    assertTrue(rawEvents.stream().anyMatch(e -> "Runtime.consoleAPICalled".equals(e.get("method").getAsString())));

    session.offEvent(listener);
    events.clear();
    rawEvents.clear();
    page.evaluate("console.log('raw event')");
    assertTrue(events.isEmpty());
    assertTrue(rawEvents.stream().anyMatch(e -> "Runtime.consoleAPICalled".equals(e.get("method").getAsString())));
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
  void shouldThrowNiceErrors(Page page) {
    CDPSession cdpSession = page.context().newCDPSession(page);

    PlaywrightException exception = assertThrows(PlaywrightException.class, () -> {
      cdpSession.send("ThisCommand.DoesNotExist");
    });
    assertTrue(exception.getMessage().contains("'ThisCommand.DoesNotExist' wasn't found"));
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
