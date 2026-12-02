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

import com.microsoft.playwright.fixtures.Fixture;
import com.microsoft.playwright.fixtures.PlaywrightTest;

import java.time.Duration;
import java.time.Instant;

import static com.microsoft.playwright.Utils.waitForCondition;
import static org.junit.jupiter.api.Assertions.*;

public class TestWebSocket {
  @Fixture
  WebSocketServerImpl webSocketServer() throws InterruptedException {
    return WebSocketServerImpl.create();
  }

  private void waitForCondition(Page page, boolean[] condition) {
    assertEquals(1, condition.length);
    Instant start = Instant.now();
    while (!condition[0]) {
      page.waitForTimeout(100);
      assertTrue(Duration.between(start, Instant.now()).getSeconds() < 30, "Timed out");
    }
  }

  @PlaywrightTest
  void shouldCallFrameReceivedPredicate(Page page, WebSocketServerImpl webSocketServer) {
    com.microsoft.playwright.WebSocket ws = page.waitForWebSocket(() -> {
      page.evaluate("port => {\n" +
        "  window.ws = new WebSocket('ws://localhost:' + port + '/ws');\n" +
        "}", webSocketServer.getPort());
    });

    String[] text = {null};
    WebSocketFrame frame = ws.waitForFrameReceived(new WebSocket.WaitForFrameReceivedOptions()
        .setPredicate(webSocketFrame -> {
          if (!"incoming".equals(webSocketFrame.text())) {
            return false;
          }
          text[0] = webSocketFrame.text();
          return true;
        }), () -> {});
    assertEquals("incoming", text[0]);
    assertEquals("incoming", frame.text());
  }

  @PlaywrightTest
  void shouldCallFrameSentPredicate(Page page, WebSocketServerImpl webSocketServer) {
    com.microsoft.playwright.WebSocket ws = page.waitForWebSocket(() -> {
      page.evaluate("port => {\n" +
        "  window.ws = new WebSocket('ws://localhost:' + port + '/ws');\n" +
        "  return new Promise(f => ws.addEventListener('open', f));\n" +
        "}", webSocketServer.getPort());
    });

    String[] text = {null};
    WebSocketFrame frame = ws.waitForFrameSent(new WebSocket.WaitForFrameSentOptions()
      .setPredicate(webSocketFrame -> {
        if (!"outgoing".equals(webSocketFrame.text())) {
          return false;
        }
        text[0] = webSocketFrame.text();
        return true;
      }), () -> page.evaluate("ws.send('outgoing');"));
    assertEquals("outgoing", text[0]);
    assertEquals("outgoing", frame.text());
  }

  @PlaywrightTest
  void shouldRespectFrameReceivedTimeout(Page page, WebSocketServerImpl webSocketServer) {
    com.microsoft.playwright.WebSocket ws = page.waitForWebSocket(() -> {
      page.evaluate("port => {\n" +
        "  window.ws = new WebSocket('ws://localhost:' + port + '/ws');\n" +
        "  return new Promise(f => ws.addEventListener('open', f))\n" +
        "}", webSocketServer.getPort());
    });

    PlaywrightException e = assertThrows(PlaywrightException.class, () -> {
      ws.waitForFrameReceived(new WebSocket.WaitForFrameReceivedOptions()
        .setPredicate(webSocketFrame -> false).setTimeout(1), () -> {});
    });
    assertTrue(e.getMessage().contains("Timeout"), e.getMessage());
  }

  @PlaywrightTest
  void shouldRespectFrameSentTimeout(Page page, WebSocketServerImpl webSocketServer) {
    com.microsoft.playwright.WebSocket ws = page.waitForWebSocket(() -> {
      page.evaluate("port => {\n" +
        "  window.ws = new WebSocket('ws://localhost:' + port + '/ws');\n" +
        "  return new Promise(f => ws.addEventListener('open', f));\n" +
        "}", webSocketServer.getPort());
    });

    PlaywrightException e = assertThrows(PlaywrightException.class, () -> {
      ws.waitForFrameSent(new WebSocket.WaitForFrameSentOptions()
        .setPredicate(webSocketFrame -> false).setTimeout(1), () -> page.evaluate("ws.send('outgoing');"));
    });
    assertTrue(e.getMessage().contains("Timeout"), e.getMessage());
  }
}
