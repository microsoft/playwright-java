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
import com.microsoft.playwright.options.HttpHeader;

import java.io.OutputStreamWriter;
import java.util.List;
import java.util.stream.Collectors;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.*;

public class TestPageNetworkResponse {
  @PlaywrightTest
  void shouldReportMultipleSetCookieHeaders(Page page, Server server) {
    server.setRoute("/headers", exchange -> {
      exchange.getResponseHeaders().add("Set-Cookie", "a=b");
      exchange.getResponseHeaders().add("Set-Cookie", "c=d");
      exchange.sendResponseHeaders(200, 0);
      exchange.getResponseBody().close();
    });
    page.navigate(server.EMPTY_PAGE);
    Response response = page.waitForResponse("**/*", () -> page.evaluate("fetch('/headers')"));
    List<HttpHeader> headers = response.headersArray();
    List<String> cookies = headers.stream().filter(
      httpHeader -> "set-cookie".equals(httpHeader.name.toLowerCase())).map(h -> h.value).collect(Collectors.toList());
    assertEquals(asList("a=b", "c=d"), cookies);
    assertEquals(null, response.headerValue("not-there"));
    assertEquals("a=b\nc=d", response.headerValue("set-cookie"));
    assertEquals(asList("a=b", "c=d"), response.headerValues("set-cookie"));
  }

  @PlaywrightTest
  void shouldRejectResponseFinishedIfPageCloses(Page page, Server server) {
    page.navigate(server.EMPTY_PAGE);
    server.setRoute("/get", exchange -> {
      // In Firefox, |fetch| will be hanging until it receives |Content-Type| header
      // from server.
      exchange.getResponseHeaders().add("Content-Type", "text/plain; charset=utf-8");
      exchange.sendResponseHeaders(200, 0);
      OutputStreamWriter writer = new OutputStreamWriter(exchange.getResponseBody());
      writer.write("hello ");
      writer.flush();
    });

    // send request and wait for server response
    Response pageResponse = page.waitForResponse("**/get", () -> {
      page.evaluate("() => fetch('./get', { method: 'GET' })");
    });
    // In 1s send a request which will trigger a request event while pageResponse.finished() is still
    // on the callstack.
    page.onRequest(request -> page.close());
    page.evaluate("() => setTimeout(() => fetch('./empty.html', { method: 'GET' }), 1000)");
    PlaywrightException e = assertThrows(PlaywrightException.class, () -> pageResponse.finished());
    assertTrue(e.getMessage().contains("closed"), e.getMessage());
  }

  @PlaywrightTest
  void shouldReturnNullExistingResponseBeforeResponseReceived(Page page, Server server) {
    Request[] capturedRequest = {null};
    page.route("**/*", route -> {
      capturedRequest[0] = route.request();
      assertNull(capturedRequest[0].existingResponse());
      route.resume();
    });
    page.navigate(server.EMPTY_PAGE);
    assertNotNull(capturedRequest[0]);
  }

  @PlaywrightTest
  void shouldReturnExistingResponseAfterReceived(Page page, Server server) {
    Response[] responses = {null};
    page.onResponse(r -> responses[0] = r);
    page.navigate(server.EMPTY_PAGE);
    assertNotNull(responses[0]);
    assertEquals(responses[0], responses[0].request().existingResponse());
  }

  @PlaywrightTest
  void shouldReturnHttpVersion(Page page, Server server) {
    page.navigate(server.EMPTY_PAGE);
    Response response = page.waitForResponse("**/*", () -> page.navigate(server.EMPTY_PAGE));
    String version = response.httpVersion();
    assertTrue(version.matches("HTTP/[12](\\.[01])?"), "unexpected version: " + version);
  }

  @PlaywrightTest
  void shouldRejectResponseFinishedIfContextCloses(Page page, BrowserContext context, Server server) {
    page.navigate(server.EMPTY_PAGE);
    server.setRoute("/get", exchange -> {
      // In Firefox, |fetch| will be hanging until it receives |Content-Type| header
      // from server.
      exchange.getResponseHeaders().add("Content-Type", "text/plain; charset=utf-8");
      exchange.sendResponseHeaders(200, 0);
      OutputStreamWriter writer = new OutputStreamWriter(exchange.getResponseBody());
      writer.write("hello ");
      writer.flush();
    });

    // send request and wait for server response
    Response pageResponse = page.waitForResponse("**/get", () -> {
      page.evaluate("() => fetch('./get', { method: 'GET' })");
    });
    // In 1s send a request which will trigger a request event while pageResponse.finished() is still
    // on the callstack.
    page.onRequest(request -> context.close());
    page.evaluate("() => setTimeout(() => fetch('./empty.html', { method: 'GET' }), 1000)");
    PlaywrightException e = assertThrows(PlaywrightException.class, () -> pageResponse.finished());
    assertTrue(e.getMessage().contains("closed"), e.getMessage());
  }
}
