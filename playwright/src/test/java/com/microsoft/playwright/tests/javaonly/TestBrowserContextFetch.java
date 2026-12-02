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
import com.microsoft.playwright.options.*;
import org.junit.jupiter.api.io.TempDir;

import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.text.ParseException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.stream.Collectors;

import static com.microsoft.playwright.Utils.mapOf;
import static org.junit.jupiter.api.Assertions.*;
import java.io.OutputStreamWriter;

public class TestBrowserContextFetch {
  //     server.setRoute("/one-style.css", exchange -> exchange.getResponseBody().close());
  @PlaywrightTest
  void getShouldSupportQueryParams(BrowserContext context, Server server) throws ExecutionException, InterruptedException {
    Future<Server.Request> req = server.futureRequest("/empty.html");
    context.request().get(server.EMPTY_PAGE + "?p1=foo",
      RequestOptions.create().setQueryParam("p1", "v1").setQueryParam("парам2", "знач2"));
    assertNotNull(req.get());
    assertEquals("/empty.html?p1=foo&p1=v1&%D0%BF%D0%B0%D1%80%D0%B0%D0%BC2=%D0%B7%D0%BD%D0%B0%D1%872", req.get().url);
  }

  ;

  private static List<String> sortedCookiePairs(String cookieHeader) {
    return Arrays.stream(cookieHeader.split(";")).map(String::trim).sorted().collect(Collectors.toList());
  }

  @PlaywrightTest
  void shouldWorkWithSetHTTPCredentials(BrowserContext context, Browser browser, Server server) {
    server.setAuth("/empty.html", "user", "pass");
    APIResponse response1 = context.request().get(server.EMPTY_PAGE);
    assertEquals(401, response1.status());

    try (BrowserContext context2 = browser.newContext(
      new Browser.NewContextOptions().setHttpCredentials("user", "pass"))) {
      APIResponse response2 = context2.request().get(server.EMPTY_PAGE);
      assertEquals(200, response2.status());
    }
  }

  public static class TestData {
    public String name;
    public LocalDateTime localDateTime;
    public Date date;
    public LocalDateTime nullLocalDateTime;
    public Date nullDate;
  }

  @PlaywrightTest
  void shouldSerializeDateAndLocalDateTime(Page page, BrowserContext context, Server server) throws ExecutionException, InterruptedException, ParseException {
    Request pageReq = page.waitForRequest("**/*", () -> page.navigate(server.EMPTY_PAGE));
    Future<Server.Request> req = server.futureRequest("/empty.html");
    TestData testData = new TestData();
    testData.name = "foo";
    long currentMillis = 1671776098818L;
    testData.date = new Date(currentMillis);
    testData.localDateTime = testData.date.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
    context.request().fetch(pageReq, RequestOptions.create().setMethod("POST").setData(testData));
    assertEquals("{\"name\":\"foo\",\"localDateTime\":\"2022-12-23T06:14:58.818Z\",\"date\":\"2022-12-23T06:14:58.818Z\",\"nullLocalDateTime\":null,\"nullDate\":null}",
      new String(req.get().postBody));
  }

  @PlaywrightTest
  void shouldSupportOffsetDateTimeInData(Playwright playwright, Server server) throws ExecutionException, InterruptedException {
    APIRequestContext request = playwright.request().newContext();
    OffsetDateTime offsetDateTime = OffsetDateTime.parse("2024-07-10T10:15:30-08:00");
    Future<Server.Request> serverRequest = server.futureRequest("/empty.html");
    request.get(server.EMPTY_PAGE, RequestOptions.create().setData(mapOf("date", offsetDateTime)));
    byte[] body = serverRequest.get().postBody;
    assertEquals("{\"date\":\"2024-07-10T18:15:30.000Z\"}", new String(body));
  }

  public static class LocalDateData {
    public String name;
    public LocalDate date;
  }

  @PlaywrightTest
  void shouldSupportLocalDateInData(Playwright playwright, Server server) throws ExecutionException, InterruptedException {
    APIRequestContext request = playwright.request().newContext();
    LocalDateData testData = new LocalDateData();
    testData.name = "foo";
    testData.date = LocalDate.of(2022, 12, 23);
    Future<Server.Request> serverRequest = server.futureRequest("/empty.html");
    request.post(server.EMPTY_PAGE, RequestOptions.create().setData(testData));
    byte[] body = serverRequest.get().postBody;
    assertEquals("{\"name\":\"foo\",\"date\":\"2022-12-23\"}", new String(body));
  }

  @PlaywrightTest
  void shouldSupportMultipartFormData(BrowserContext context, Server server) throws ExecutionException, InterruptedException {
    Future<Server.Request> serverRequest = server.futureRequest("/empty.html");

    FilePayload file = new FilePayload("f.js", "text/javascript",
      "var x = 10;\r\n;console.log(x);".getBytes(StandardCharsets.UTF_8));
    APIResponse response = context.request().post(server.EMPTY_PAGE, RequestOptions.create().setMultipart(
      FormData.create()
        .set("firstName", "John")
        .set("lastName", "Doe")
        .set("file", file)));

    assertEquals("POST", serverRequest.get().method);
    List<String> contentType = serverRequest.get().headers.get("content-type");
    assertNotNull(contentType);
    assertEquals(1, contentType.size());
    assertTrue(contentType.get(0).contains("multipart/form-data"), contentType.get(0));

    String body = new String(serverRequest.get().postBody);
    assertTrue(body.contains("content-disposition: form-data; name=\"firstName\"\r\n" +
      "\r\n" +
      "John"), body);
    assertTrue(body.contains("content-disposition: form-data; name=\"lastName\"\r\n" +
      "\r\n" +
      "Doe"), body);
    assertTrue(body.contains("content-disposition: form-data; name=\"file\"; filename=\"f.js\"\r\n" +
      "content-type: text/javascript\r\n" +
      "\r\n" +
      "var x = 10;\r\n" +
      ";console.log(x);"), body);
    assertEquals(200, response.status());
  }

  @PlaywrightTest
  void shouldSupportMultipartFormDataWithPathValues(BrowserContext context, Server server, @TempDir Path tmp) throws ExecutionException, InterruptedException, IOException {
    Future<Server.Request> serverRequest = server.futureRequest("/empty.html");

    Path path = tmp.resolve("simplezip.json");
    try (FileOutputStream output = new FileOutputStream(path.toFile())) {
      output.write("{\"foo\":\"bar\"}".getBytes(StandardCharsets.UTF_8));
    }
    APIResponse response = context.request().post(server.EMPTY_PAGE, RequestOptions.create().setMultipart(
      FormData.create()
        .set("firstName", "John")
        .set("lastName", "Doe")
        .set("file", path)));

    assertEquals("POST", serverRequest.get().method);
    List<String> contentType = serverRequest.get().headers.get("content-type");
    assertNotNull(contentType);
    assertEquals(1, contentType.size());
    assertTrue(contentType.get(0).contains("multipart/form-data"), contentType.get(0));

    String body = new String(serverRequest.get().postBody);
    assertTrue(body.contains("content-disposition: form-data; name=\"firstName\"\r\n" +
      "\r\n" +
      "John"), body);
    assertTrue(body.contains("content-disposition: form-data; name=\"lastName\"\r\n" +
      "\r\n" +
      "Doe"), body);
    assertTrue(body.contains("content-disposition: form-data; name=\"file\"; filename=\"simplezip.json\"\r\n" +
      "content-type: application/json\r\n" +
      "\r\n" +
      "{\"foo\":\"bar\"}"), body);
    assertEquals(200, response.status());
  }

  @PlaywrightTest
  void shouldNotThrowWhenDataPassedForUnsupportedRequest(BrowserContext context, Server server) {
    context.request().fetch(server.EMPTY_PAGE, RequestOptions.create()
      .setMethod("GET").setData("bar"));
  }

  @PlaywrightTest
  void shouldAbortRequestsWhenBrowserContextCloses(Browser browser, Server server) {
    server.setRoute("/empty.html", exchange -> {
    });

    BrowserContext context = browser.newContext();
    Page page = context.newPage();

    page.exposeFunction("closeContext", (Object... args) -> {
      context.close();
      return null;
    });
    page.evaluate("() => setTimeout(closeContext, 1000);");
    PlaywrightException e = assertThrows(PlaywrightException.class, () -> context.request().get(server.EMPTY_PAGE));
    assertTrue(e.getMessage().contains("Request context disposed") ||
      e.getMessage().contains("Target page, context or browser has been closed"), e.getMessage());

    e = assertThrows(PlaywrightException.class, () ->  context.request().post(server.EMPTY_PAGE));
    assertTrue(e.getMessage().contains("Request context disposed") ||
      e.getMessage().contains("Target page, context or browser has been closed"), e.getMessage());
  }

  @PlaywrightTest
  void shouldWorkWithSetHTTPCredentialsAndMatchingOrigin(BrowserContext context, Browser browser, Server server) throws ExecutionException, InterruptedException {
    server.setAuth("/empty.html", "user", "pass");
    APIResponse response1 = context.request().get(server.EMPTY_PAGE);
    assertEquals(401, response1.status());

    final HttpCredentials httpCredentials = new HttpCredentials("user", "pass");
    httpCredentials.setOrigin(server.PREFIX);
    try (BrowserContext context2 = browser.newContext(
      new Browser.NewContextOptions().setHttpCredentials(httpCredentials))) {
      APIResponse response2 = context2.request().get(server.EMPTY_PAGE);
      assertEquals(200, response2.status());
    }
  }

  @PlaywrightTest
  void shouldWorkWithSetHTTPCredentialsAndMatchingOriginCaseInsensitive(BrowserContext context, Browser browser, Server server) throws ExecutionException, InterruptedException {
    server.setAuth("/empty.html", "user", "pass");
    APIResponse response1 = context.request().get(server.EMPTY_PAGE);
    assertEquals(401, response1.status());

    final HttpCredentials httpCredentials = new HttpCredentials("user", "pass");
    httpCredentials.setOrigin(server.PREFIX.toUpperCase());
    try (BrowserContext context2 = browser.newContext(
      new Browser.NewContextOptions().setHttpCredentials(httpCredentials))) {
      APIResponse response2 = context2.request().get(server.EMPTY_PAGE);
      assertEquals(200, response2.status());
    }
  }

  @PlaywrightTest
  void shouldReturnErrorWithCorrectCredentialsAndWrongOriginScheme(Browser browser, Server server) {
    server.setAuth("/empty.html", "user", "pass");
    final HttpCredentials httpCredentials = new HttpCredentials("user", "pass");
    httpCredentials.setOrigin(Utils.generateDifferentOriginScheme(server));
    try (BrowserContext context = browser.newContext(new Browser.NewContextOptions().setHttpCredentials(httpCredentials))) {
      APIResponse response = context.request().get(server.EMPTY_PAGE);
      assertEquals(401, response.status());
    }
  }

  @PlaywrightTest
  void shouldReturnErrorWithCorrectCredentialsAndWrongOriginHostname(Browser browser, Server server) {
    server.setAuth("/empty.html", "user", "pass");
    final HttpCredentials httpCredentials = new HttpCredentials("user", "pass");
    httpCredentials.setOrigin(Utils.generateDifferentOriginHostname(server));
    try (BrowserContext context = browser.newContext(new Browser.NewContextOptions().setHttpCredentials(httpCredentials))) {
      APIResponse response = context.request().get(server.EMPTY_PAGE);
      assertEquals(401, response.status());
    }
  }

  @PlaywrightTest
  void shouldReturnErrorWithCorrectCredentialsAndWrongOriginPort(Browser browser, Server server) {
    server.setAuth("/empty.html", "user", "pass");
    final HttpCredentials httpCredentials = new HttpCredentials("user", "pass");
    httpCredentials.setOrigin(Utils.generateDifferentOriginPort(server));
    try (BrowserContext context = browser.newContext(new Browser.NewContextOptions().setHttpCredentials(httpCredentials))) {
      APIResponse response = context.request().get(server.EMPTY_PAGE);
      assertEquals(401, response.status());
    }
  }

  @PlaywrightTest
  void shouldSerializeNullValuesInPostData(BrowserContext context, Server server) throws ExecutionException, InterruptedException {
    Future<Server.Request> req = server.futureRequest("/empty.html");
    APIResponse response = context.request().post(server.EMPTY_PAGE, RequestOptions.create().setData(mapOf("foo", null)));
    assertEquals(200, response.status());
    assertEquals("{\"foo\":null}", new String(req.get().postBody));
  }

  @PlaywrightTest
  void shouldCloseContextAfterRequestDispose(Browser browser) {
    BrowserContext context = browser.newContext();
    context.request().dispose();
    context.close();
  }

  @PlaywrightTest
  void shouldReturnErrorWithWrongCredentials(Browser browser, Server server) {
    server.setAuth("/empty.html", "user", "pass");
    try (BrowserContext context = browser.newContext(
      new Browser.NewContextOptions().setHttpCredentials("user", "wrong"))) {
      APIResponse response = context.request().get(server.EMPTY_PAGE);
      assertEquals(401, response.status());
    }
  }

  @PlaywrightTest
  public void shouldRetryECONNRESET(BrowserContext context, Server server) {
    int[] requestCount = {0};
    server.setRoute("/test", exchange -> {
      if (requestCount[0]++ < 3) {
        exchange.close();
        return;
      }
      exchange.getResponseHeaders().add("Content-Type", "text/plain");
      exchange.sendResponseHeaders(200, 0);
      try (OutputStreamWriter writer = new OutputStreamWriter(exchange.getResponseBody())) {
        writer.write("Hello!");
      }
    });

    APIRequestContext requestContext = context.request();
    APIResponse response = requestContext.get(server.PREFIX + "/test",
      RequestOptions.create().setMaxRetries(3));

    assertEquals(200, response.status());
    assertEquals("Hello!", response.text());
    assertEquals(4, requestCount[0]);
  }
}
