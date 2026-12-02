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
import com.microsoft.playwright.options.HarNotFound;
import org.junit.jupiter.api.io.TempDir;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import static com.microsoft.playwright.Utils.copy;
import static org.junit.jupiter.api.Assertions.*;

public class TestBrowserContextHar {
  private void setJsonRoute(Server server, String path, String json) {
    server.setRoute(path, exchange -> {
      exchange.getResponseHeaders().add("Content-Type", "application/json");
      byte[] body = json.getBytes(StandardCharsets.UTF_8);
      exchange.sendResponseHeaders(200, body.length);
      try (OutputStream out = exchange.getResponseBody()) {
        out.write(body);
      }
    });
  }

  @PlaywrightTest
  void shouldNotInterceptAPIRequestContextRequestsByDefault(Browser browser, Server server, @TempDir Path tmpDir) {
    setJsonRoute(server, "/api/data", "{\"hello\": \"live\"}");
    Path harPath = tmpDir.resolve("api.har");
    try (BrowserContext context1 = browser.newContext()) {
      context1.routeFromHAR(harPath, new BrowserContext.RouteFromHAROptions().setUpdate(true));
      Page page1 = context1.newPage();
      page1.navigate(server.EMPTY_PAGE);
      page1.request().get(server.PREFIX + "/api/data");
    }

    // Without the option, the live network is hit.
    setJsonRoute(server, "/api/data", "{\"hello\": \"fresh\"}");
    try (BrowserContext context2 = browser.newContext()) {
      context2.routeFromHAR(harPath, new BrowserContext.RouteFromHAROptions().setNotFound(HarNotFound.FALLBACK));
      Page page2 = context2.newPage();
      APIResponse replayed = page2.request().get(server.PREFIX + "/api/data");
      assertEquals("{\"hello\": \"fresh\"}", replayed.text());
    }
  }
}
