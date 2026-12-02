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
import com.microsoft.playwright.APIRequest.NewContextOptions;
import com.microsoft.playwright.fixtures.PlaywrightTest;
import com.microsoft.playwright.options.Cookie;
import com.microsoft.playwright.options.RequestOptions;

import java.io.OutputStreamWriter;
import java.io.Writer;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.stream.Collectors;

import static com.microsoft.playwright.Utils.mapOf;
import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.*;

public class TestGlobalFetch {
  private static final List<String> HTTP_METHODS = asList("GET", "PUT", "POST", "OPTIONS", "HEAD", "PATCH");

  @PlaywrightTest
  void shouldHaveJavaInDefaultUesrAgent(Playwright playwright, Server server) throws ExecutionException, InterruptedException {
    APIRequestContext request = playwright.request().newContext(new APIRequest.NewContextOptions());
    Future<Server.Request> serverRequest = server.futureRequest("/empty.html");
    APIResponse response = request.get(server.EMPTY_PAGE);
    assertTrue(response.ok());
    assertEquals(server.EMPTY_PAGE, response.url());
    String version = System.getProperty("java.version");
    if (version.startsWith("1.")) {
      version = version.substring(2, 3);
    } else {
      int dot = version.indexOf(".");
      if (dot != -1) {
        version =  version.substring(0, dot);
      }
    }
    assertTrue(serverRequest.get().headers.get("user-agent").get(0).contains("java/" + version));
  }

  private static List<String> cookieNames(List<Cookie> cookies) {
    return cookies.stream().map(c -> c.name).collect(Collectors.toList());
  }

  private static List<String> sortedCookieValues(APIRequestContext request) {
    return request.cookies().stream().map(c -> c.value).sorted().collect(Collectors.toList());
  }

  void shouldUseSocksProxy() {
  }

  void shouldPassProxyCredentials() {
  }

  @PlaywrightTest
  void shouldSetPlaywrightAsUserAgent(Playwright playwright, Server server) throws ExecutionException, InterruptedException {
    APIRequestContext request = playwright.request().newContext();
    Future<Server.Request> serverRequest = server.futureRequest("/empty.html");
    request.get(server.EMPTY_PAGE);
    List<String> headers = serverRequest.get().headers.get("user-agent");
    assertNotNull(headers);
    assertEquals(1, headers.size());
    assertTrue(headers.get(0).startsWith("Playwright/"), headers.get(0));
  }

  void shouldBeAbleToConstructWithContextOptions() {
  }

  private static final List<Object> values = asList(
    mapOf("foo", "bar"),
    new Object[] {"foo", "bar", 2021},
    "foo",
    true,
    2021
  );

  @PlaywrightTest
  void shouldJsonStringifyTypeBodyWhenContentTypeIsApplicationJson(Playwright playwright, Server server) throws ExecutionException, InterruptedException {
    APIRequestContext request = playwright.request().newContext();
    for (Object value : values) {
      Future<Server.Request> req = server.futureRequest("/empty.html");
      request.post(server.EMPTY_PAGE, RequestOptions.create().setHeader("content-type", "application/json").setData(value));
      byte[] body = req.get().postBody;
      assertEquals(new Gson().toJson(value), new String(body));
    }
    request.dispose();
  }

  @PlaywrightTest
  void shouldNotModifyRequestMethodInOptions(Playwright playwright, Server server) {
    APIRequestContext request = playwright.request().newContext();
    server.setRoute("/empty.html", exchange -> {
      exchange.getResponseHeaders().set("Content-type", "text/plain");
      exchange.sendResponseHeaders(200, 0);
      try (Writer writer = new OutputStreamWriter(exchange.getResponseBody())) {
        writer.write(exchange.getRequestMethod());
      }
    });
    RequestOptions options = RequestOptions.create();
    options.setTimeout(10000);
    {
      APIResponse response = request.fetch(server.EMPTY_PAGE, options);
      assertTrue(response.ok());
      assertEquals("GET", response.text());
    }
    {
      APIResponse response = request.delete(server.EMPTY_PAGE, options);
      assertTrue(response.ok());
      assertEquals("DELETE", response.text());
    }
    {
      APIResponse response = request.put(server.EMPTY_PAGE, options);
      assertTrue(response.ok());
      assertEquals("PUT", response.text());
    }
    request.dispose();
  }

  @PlaywrightTest
  void shouldSupportDisposeReason(Playwright playwright, Server server) {
    APIRequestContext request = playwright.request().newContext();
    request.dispose(new APIRequestContext.DisposeOptions().setReason("My reason"));
    PlaywrightException e = assertThrows(PlaywrightException.class, () -> request.get(server.EMPTY_PAGE));
    assertTrue(e.getMessage().contains("My reason"), e.getMessage());
  }

}
