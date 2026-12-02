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

import com.microsoft.playwright.fixtures.BrowserName;
import com.microsoft.playwright.fixtures.DisabledOnBrowser;
import com.microsoft.playwright.fixtures.PlaywrightTest;
import com.microsoft.playwright.options.*;

import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.regex.Pattern;

import static com.microsoft.playwright.Utils.mapOf;
import static com.microsoft.playwright.fixtures.BrowserName.CHROMIUM;
import static com.microsoft.playwright.fixtures.BrowserName.FIREFOX;
import static com.microsoft.playwright.fixtures.BrowserName.WEBKIT;
import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.*;

public class TestPageRoute {

  @PlaywrightTest
  void shouldIntercept(Page page, Server server) {
    boolean[] intercepted = {false};
    page.route("**/empty.html", route -> {
      Request request = route.request();
      assertEquals(request, route.request());
      assertTrue(request.url().contains("empty.html"));
      assertNotNull(request.headers().get("user-agent"));
      assertEquals("GET", request.method());
      assertNull(request.postData());
      assertTrue(request.isNavigationRequest());
      assertEquals("document", request.resourceType());
      assertTrue(request.frame() == page.mainFrame());
      assertEquals("about:blank", request.frame().url());
      route.resume();
      intercepted[0] = true;
    });
    Response response = page.navigate(server.EMPTY_PAGE);
    assertTrue(response.ok());
    assertTrue(intercepted[0]);
  }


  @PlaywrightTest
  void shouldUnroute(Page page, Server server) {
    List<Integer> intercepted = new ArrayList<>();
    page.route("**/*", route -> {
      intercepted.add(1);
      route.fallback();
    });

    page.route("**/empty.html", route -> {
      intercepted.add(2);
      route.fallback();
    });
    page.route("**/empty.html", route -> {
      intercepted.add(3);
      route.fallback();
    });
    Consumer<Route> handler4 = route -> {
      intercepted.add(4);
      route.fallback();
    };
    page.route(Pattern.compile("empty.html"), handler4);
    page.navigate(server.EMPTY_PAGE);
    assertEquals(asList(4, 3, 2, 1), intercepted);

    intercepted.clear();
    page.unroute(Pattern.compile("empty.html"), handler4);
    page.navigate(server.EMPTY_PAGE);
    assertEquals(asList(3, 2, 1), intercepted);

    intercepted.clear();
    page.unroute("**/empty.html");
    page.navigate(server.EMPTY_PAGE);
    assertEquals(asList(1), intercepted);
  }

  @PlaywrightTest
  void shouldUnrouteNonExistentPatternHandler(Page page, Server server) {
    List<Integer> intercepted = new ArrayList<>();
    page.route(Pattern.compile("empty.html"), route -> {
      intercepted.add(1);
      route.fallback();
    });
    page.unroute("**/*");
    page.navigate(server.EMPTY_PAGE);
    assertEquals(asList( 1), intercepted);
  }

  @PlaywrightTest
  void shouldNotSupportQuestionMarkInGlobPattern(Page page, Server server) {
    server.setRoute("/index", exchange -> {
      exchange.sendResponseHeaders(200, 0);
      try (OutputStreamWriter writer = new OutputStreamWriter(exchange.getResponseBody())) {
        writer.write("index-no-hello");
      }
    });
    server.setRoute("/index123hello", exchange -> {
      exchange.sendResponseHeaders(200, 0);
      try (OutputStreamWriter writer = new OutputStreamWriter(exchange.getResponseBody())) {
        writer.write("index123hello");
      }
    });
    server.setRoute("/index?hello", exchange -> {
      exchange.sendResponseHeaders(200, 0);
      try (OutputStreamWriter writer = new OutputStreamWriter(exchange.getResponseBody())) {
        writer.write("index?hello");
      }
    });
    server.setRoute("/index1hello", exchange -> {
      exchange.sendResponseHeaders(200, 0);
      try (OutputStreamWriter writer = new OutputStreamWriter(exchange.getResponseBody())) {
        writer.write("index1hello");
      }
    });

    page.route("**/index?hello", route -> {
      route.fulfill(new Route.FulfillOptions().setBody("intercepted any character"));
    });

    page.route("**/index\\?hello", route -> {
      route.fulfill(new Route.FulfillOptions().setBody("intercepted question mark"));
    });

    page.navigate(server.PREFIX + "/index?hello");
    assertTrue(page.content().contains("intercepted question mark"), page.content());

    page.navigate(server.PREFIX + "/index");
    assertTrue(page.content().contains("index-no-hello"), page.content());

    page.navigate(server.PREFIX + "/index1hello");
    assertFalse(page.content().contains("intercepted any character"), page.content());
    assertTrue(page.content().contains("index1hello"), page.content());

    page.navigate(server.PREFIX + "/index123hello");
    assertTrue(page.content().contains("index123hello"), page.content());
  }

  @PlaywrightTest
  void shouldUnroutePredicate(Page page, Server server) {
    List<Integer> intercepted = new ArrayList<>();
    Predicate<String> predicate = r -> true;
    page.route(predicate, route -> {
      intercepted.add(1);
      route.fallback();
    });
    page.route(predicate, route -> {
      intercepted.add(2);
      route.fallback();
    });
    Consumer<Route> handler3 = route -> {
      intercepted.add(3);
      route.fallback();
    };
    page.route(predicate, handler3);

    page.navigate(server.EMPTY_PAGE);
    assertEquals(asList(3, 2, 1), intercepted);

    intercepted.clear();
    page.unroute(predicate, handler3);
    page.navigate(server.EMPTY_PAGE);
    assertEquals(asList(2, 1), intercepted);

    intercepted.clear();
    page.unroute(predicate);
    page.navigate(server.EMPTY_PAGE);
    assertEquals(asList(), intercepted);
  }

  @PlaywrightTest
  void shouldWorkWhenPOSTIsRedirectedWith302(Page page, Server server) {
    server.setRedirect("/rredirect", "/empty.html");
    page.navigate(server.EMPTY_PAGE);
    page.route("**/*", route -> route.resume());
    page.setContent("<form action='/rredirect' method='post'>\n" +
      "  <input type='hidden' id='foo' name='foo' value='FOOBAR'>\n" +
      "</form>");
    page.waitForNavigation(() -> page.evalOnSelector("form", "form => form.submit()"));
  }

  // @see https://github.com/GoogleChrome/puppeteer/issues/3973
  @PlaywrightTest
  void shouldWorkWhenHeaderManipulationHeadersWithRedirect(Page page, Server server) {
    server.setRedirect("/rrredirect", "/empty.html");
    page.route("**/*", route -> {
      Map<String, String> headers = new HashMap<>(route.request().headers());
      headers.put("foo", "bar");
      route.resume(new Route.ResumeOptions().setHeaders(headers));
    });
    page.navigate(server.PREFIX + "/rrredirect");
  }

  // @see https://github.com/GoogleChrome/puppeteer/issues/4743
  @PlaywrightTest
  void shouldBeAbleToRemoveHeaders(Page page, Server server) throws ExecutionException, InterruptedException {
    page.navigate(server.PREFIX + "/empty.html");
    page.route("**/*", route -> {
      Map<String, String> headers = new HashMap<>(route.request().headers());
      headers.remove("foo");
      route.resume(new Route.ResumeOptions().setHeaders(headers));
    });

    Future<Server.Request> serverRequest = server.futureRequest("/title.html");
    page.evaluate("url => fetch(url, { headers: {foo: 'bar'} })", server.PREFIX + "/title.html");
    assertFalse(serverRequest.get().headers.containsKey("foo"));
  }

  @PlaywrightTest
  void shouldContainRefererHeader(Page page, Server server) {
    List<Request> requests = new ArrayList<>();
    page.route("**/*", route -> {
      requests.add(route.request());
      route.resume();
    });
    page.navigate(server.PREFIX + "/one-style.html");
    assertTrue(requests.get(1).url().contains("/one-style.css"));
    assertTrue(requests.get(1).headers().containsKey("referer"));
    assertTrue(requests.get(1).headers().get("referer").contains("/one-style.html"));
  }

  @PlaywrightTest
  void shouldProperlyReturnNavigationResponseWhenURLHasCookies(Page page, BrowserContext context, Server server) {
    // Setup cookie.
    page.navigate(server.EMPTY_PAGE);
    context.addCookies(asList(new Cookie("foo", "bar")
      .setUrl(server.EMPTY_PAGE)));
    // Setup request interception.
    page.route("**/*", route -> route.resume());
    Response response = page.reload();
    assertEquals(200, response.status());
  }

  @PlaywrightTest
  void shouldShowCustomHTTPHeaders(Page page, Server server) {
    page.setExtraHTTPHeaders(mapOf("foo", "bar"));
    page.route("**/*", route -> {
      assertEquals("bar", route.request().headers().get("foo"));
      route.resume();
    });
    Response response = page.navigate(server.EMPTY_PAGE);
    assertTrue(response.ok());
  }

  // @see https://github.com/GoogleChrome/puppeteer/issues/4337
  @PlaywrightTest
  @DisabledOnBrowser(value = WEBKIT, reason = "fixme")
  void shouldWorkWithRedirectInsideSyncXHR(Page page, Server server) {
    page.navigate(server.EMPTY_PAGE);
    server.setRedirect("/logo.png", "/pptr.png");
    page.route("**/*", route -> route.resume());
    Object status = page.evaluate("async () => {\n" +
      "  const request = new XMLHttpRequest();\n" +
      "  request.open('GET', '/logo.png', false);  // `false` makes the request synchronous\n" +
      "  request.send(null);\n" +
      "  return request.status;\n" +
      "}");
    assertEquals(200, status);
  }

  @PlaywrightTest
  void shouldWorkWithCustomRefererHeaders(Page page, Server server) {
    page.setExtraHTTPHeaders(mapOf("referer", server.EMPTY_PAGE));
    page.route("**/*", route -> {
      String referer = route.request().headers().get("referer");
      assertNotNull(referer);
      assertTrue(referer.contains(server.EMPTY_PAGE), referer);
      route.resume();
    });
    Response response = page.navigate(server.EMPTY_PAGE);
    assertTrue(response.ok());
  }

  @PlaywrightTest
  void shouldBeAbortable(Page page, Server server) {
    page.route(Pattern.compile(".*\\.css$"), route -> route.abort());
    boolean[] failed = {false};
    page.onRequestFailed(request -> {
      if (request.url().contains(".css"))
        failed[0] = true;
    });
    Response response = page.navigate(server.PREFIX + "/one-style.html");
    assertTrue(response.ok());
    assertNull(response.request().failure());
    assertTrue(failed[0]);
  }

  @PlaywrightTest
  void shouldBeAbortableWithCustomErrorCodes(Page page, Server server, BrowserName browserName) {
    page.route("**/*", route -> route.abort("internetdisconnected"));
    Request[] failedRequest = {null};
    page.onRequestFailed(r -> failedRequest[0] = r);
    assertThrows(PlaywrightException.class, () -> page.navigate(server.EMPTY_PAGE));
    assertNotNull(failedRequest[0]);
    if (browserName == WEBKIT) {
      assertEquals("Blocked by Web Inspector", failedRequest[0].failure());
    } else if (browserName == FIREFOX) {
      assertEquals("NS_ERROR_OFFLINE", failedRequest[0].failure());
    } else {
      assertEquals("net::ERR_INTERNET_DISCONNECTED", failedRequest[0].failure());
    }
  }

  @PlaywrightTest
  void shouldSendReferer(Page page, Server server) throws ExecutionException, InterruptedException {
    page.setExtraHTTPHeaders(mapOf("referer", "http://google.com/"));
    page.route("**/*", route -> route.resume());
    Future<Server.Request> request = server.futureRequest("/grid.html");
    page.navigate(server.PREFIX + "/grid.html");
    assertEquals(asList("http://google.com/"), request.get().headers.get("referer"));
  }

  @PlaywrightTest
  void shouldFailNavigationWhenAbortingMainResource(Page page, Server server, BrowserName browserName) {
    page.route("**/*", route -> route.abort());
    PlaywrightException e = assertThrows(PlaywrightException.class, () -> page.navigate(server.EMPTY_PAGE));
    if (browserName == WEBKIT)
      assertTrue(e.getMessage().contains("Blocked by Web Inspector"), e.getMessage());
    else if (browserName == FIREFOX)
      assertTrue(e.getMessage().contains("NS_ERROR_FAILURE"));
    else
      assertTrue(e.getMessage().contains("net::ERR_FAILED"));
  }


  @PlaywrightTest
  void shouldNotWorkWithRedirects(Page page, Server server) {
    List<Request> intercepted = new ArrayList<>();
    page.route("**/*", route -> {
      route.resume();
      intercepted.add(route.request());
    });
    server.setRedirect("/non-existing-page.html", "/non-existing-page-2.html");
    server.setRedirect("/non-existing-page-2.html", "/non-existing-page-3.html");
    server.setRedirect("/non-existing-page-3.html", "/non-existing-page-4.html");
    server.setRedirect("/non-existing-page-4.html", "/empty.html");

    Response response = page.navigate(server.PREFIX + "/non-existing-page.html");
    assertEquals(200, response.status());
    assertTrue(response.url().contains("empty.html"));

    assertEquals(1, intercepted.size());
    assertEquals("document", intercepted.get(0).resourceType());
    assertTrue(intercepted.get(0).isNavigationRequest());
    assertTrue(intercepted.get(0).url().contains("/non-existing-page.html"));

    List<Request> chain = new ArrayList<>();
    for (Request r = response.request(); r != null; r = r.redirectedFrom()) {
      chain.add(r);
      assertTrue(r.isNavigationRequest());
    }
    assertEquals(5, chain.size());
    assertTrue(chain.get(0).url().contains("/empty.html"));
    assertTrue(chain.get(1).url().contains("/non-existing-page-4.html"));
    assertTrue(chain.get(2).url().contains("/non-existing-page-3.html"));
    assertTrue(chain.get(3).url().contains("/non-existing-page-2.html"));
    assertTrue(chain.get(4).url().contains("/non-existing-page.html"));
    for (int i = 0; i < chain.size(); i++) {
      assertEquals(i != 0 ? chain.get(i - 1) : null, chain.get(i).redirectedTo());
    }
  }

  @PlaywrightTest
  void shouldWorkWithRedirectsForSubresources(Page page, Server server, BrowserName browserName) {
    List<Request> intercepted = new ArrayList<>();
    page.route("**/*", route -> {
      route.resume();
      intercepted.add(route.request());
    });
    server.setRedirect("/one-style.css", "/two-style.css");
    server.setRedirect("/two-style.css", "/three-style.css");
    server.setRedirect("/three-style.css", "/four-style.css");
    server.setRoute("/four-style.css", exchange -> {
      exchange.sendResponseHeaders(200, 0);
      try (OutputStreamWriter writer = new OutputStreamWriter(exchange.getResponseBody())) {
        writer.write("body {box-sizing: border-box; } ");
      }
    });
    Response response = page.navigate(server.PREFIX + "/one-style.html");
    assertEquals(200, response.status());
    assertTrue(response.url().contains("one-style.html"));

    // In firefox one-style.css is requested multiple times.
    if (browserName == FIREFOX) {
      assertTrue(intercepted.size() > 1);
    } else {
      assertEquals(2, intercepted.size());
    }
    assertEquals("document", intercepted.get(0).resourceType());
    assertTrue(intercepted.get(0).url().contains("one-style.html"));

    Request r = intercepted.get(1);
    for (String url : asList("/one-style.css", "/two-style.css", "/three-style.css", "/four-style.css")) {
      assertEquals("stylesheet", r.resourceType());
      assertTrue(r.url().contains(url), "actual: " + r.url() + "; expected: " + url);
      r = r.redirectedTo();
    }
    assertNull(r);
  }

  @PlaywrightTest
  void shouldResumeABurstOfRequests(Page page, Server server) {
    // https://github.com/microsoft/playwright-java/issues/2068
    page.navigate(server.EMPTY_PAGE);
    int[] handled = {0};
    page.route("**/*", route -> {
      ++handled[0];
      route.resume();
    });
    assertEquals(3000, page.evaluate("() => Promise.allSettled(" +
      "Array.from({length: 3000}, (_, i) => fetch('/empty.html?i=' + i)))" +
      ".then(results => results.length)"));
    assertEquals(3000, handled[0]);
  }

  @PlaywrightTest
  void shouldAbortAndFulfillABurstOfRequests(Page page, Server server) {
    // https://github.com/microsoft/playwright-java/issues/2068
    page.navigate(server.EMPTY_PAGE);
    int[] handled = {0};
    page.route("**/*", route -> {
      if (++handled[0] % 2 == 0) {
        route.abort();
      } else {
        route.fulfill(new Route.FulfillOptions().setBody("ok"));
      }
    });
    assertEquals(1500, page.evaluate("() => Promise.allSettled(" +
      "Array.from({length: 3000}, (_, i) => fetch('/empty.html?i=' + i)))" +
      ".then(results => results.filter(r => r.status === 'fulfilled').length)"));
    assertEquals(3000, handled[0]);
  }

  @PlaywrightTest
  void shouldWorkWithEqualRequests(Page page, Server server) {
    page.navigate(server.EMPTY_PAGE);
    AtomicInteger responseCount = new AtomicInteger(1);
    server.setRoute("/zzz", exchange -> {
      exchange.sendResponseHeaders(200, 0);
      try (OutputStreamWriter writer = new OutputStreamWriter(exchange.getResponseBody())) {
        writer.write((responseCount.getAndIncrement()) * 11 + "");
      }
    });

    boolean[] spinner = {false};
    // Cancel 2nd request.
    page.route("**/*", route -> {
      if (spinner[0]) {
        route.abort();
      } else {
        route.resume();
      }
      spinner[0] = !spinner[0];
    });
    List<Object> results = new ArrayList<>();
    for (int i = 0; i < 3; i++) {
      results.add(page.evaluate("() => fetch('/zzz').then(response => response.text()).catch(e => 'FAILED')"));
    }
    assertEquals(asList("11", "FAILED", "22"), results);
  }

  @PlaywrightTest
  void shouldNavigateToDataURLAndNotFireDataURLRequests(Page page) {
    List<Request> requests = new ArrayList<>();
    page.route("**/*", route -> {
      requests.add(route.request());
      route.resume();
    });
    String dataURL = "data:text/html,<div>yo</div>";
    Response response = page.navigate(dataURL);
    assertNull(response);
    assertEquals(0, requests.size());
  }

  @PlaywrightTest
  void shouldBeAbleToFetchDataURLAndNotFireDataURLRequests(Page page, Server server) {
    page.navigate(server.EMPTY_PAGE);
    List<Request> requests = new ArrayList<>();
    page.route("**/*", route -> {
      requests.add(route.request());
      route.resume();
    });
    String dataURL = "data:text/html,<div>yo</div>";
    Object text = page.evaluate("url => fetch(url).then(r => r.text())", dataURL);
    assertEquals("<div>yo</div>", text);
    assertEquals(0, requests.size());
  }

  @PlaywrightTest
  void shouldNavigateToURLWithHashAndAndFireRequestsWithoutHash(Page page, Server server) {
    List<Request> requests = new ArrayList<>();
    page.route("**/*", route -> {
      requests.add(route.request());
      route.resume();
    });
    Response response = page.navigate(server.EMPTY_PAGE + "#hash");
    assertEquals(200, response.status());
    assertEquals(server.EMPTY_PAGE, response.url());
    assertEquals(1, requests.size());
    assertEquals(server.EMPTY_PAGE, requests.get(0).url());
  }

  @PlaywrightTest
  void shouldWorkWithEncodedServer(Page page, Server server) throws InterruptedException {
    // The requestWillBeSent will report encoded URL, whereas interception will
    // report URL as-is. @see crbug.com/759388
    page.route("**/*", route -> route.resume());
    Response response = page.navigate(server.PREFIX + "/some nonexisting page");
    assertEquals(404, response.status());
  }

  @PlaywrightTest
  void shouldWorkWithBadlyEncodedServer(Page page, Server server) {
    server.setRoute("/malformed", exchange -> {
      exchange.sendResponseHeaders(200, 0);
      exchange.getResponseBody().close();
    });
    page.route("**/*", route -> route.resume());
    Response response = page.navigate(server.PREFIX + "/malformed?rnd=%911");
    assertEquals(200, response.status());
  }

  @PlaywrightTest
  void shouldWorkWithEncodedServer2(Page page, Server server, BrowserName browserName) {
    // The requestWillBeSent will report URL as-is, whereas interception will
    // report encoded URL for stylesheet. @see crbug.com/759388
    List<Request> requests = new ArrayList<>();
    page.route("**/*", route -> {
      route.resume();
      requests.add(route.request());
    });
    Response response = page.navigate("data:text/html,<link rel='stylesheet' href='" + server.PREFIX + "/fonts?helvetica|arial'/>");
    assertNull(response);
    // In firefox linked resource is requested multiple times.
    if (browserName == FIREFOX) {
      assertTrue(requests.size() > 0);
    } else {
      assertEquals(1, requests.size());
    }
    // Java server fails to handle such requests.
    // assertEquals(404, requests.get(0).response().status());
  }

  @PlaywrightTest
  void shouldNotThrowIfResumeIsCalledAfterRouteHandlerFinished(Page page, Server server) {
    page.setContent("<iframe></iframe>");
    Route[] route = {null};
    page.route("**/*", r -> route[0] = r);
    // Wait for request interception.
    page.waitForRequest("**", () -> page.evalOnSelector("iframe", "(frame, url) => frame.src = url", server.EMPTY_PAGE));
    // Delete frame to cause request to be canceled.
    page.evalOnSelector("iframe", "frame => frame.remove()");
    route[0].resume();
  }

  @PlaywrightTest
  void shouldInterceptMainResourceDuringCrossProcessNavigation(Page page, Server server) {
    page.navigate(server.EMPTY_PAGE);
    boolean[] intercepted = {false};
    page.route(server.CROSS_PROCESS_PREFIX + "/empty.html", route -> {
      intercepted[0] = true;
      route.resume();
    });
    Response response = page.navigate(server.CROSS_PROCESS_PREFIX + "/empty.html");
    assertTrue(response.ok());
    assertTrue(intercepted[0]);
  }

  @PlaywrightTest
  @DisabledOnBrowser(value = WEBKIT, reason = "fixme")
  void shouldFulfillWithRedirectStatus(Page page, Server server) {
    page.navigate(server.PREFIX + "/title.html");
    server.setRoute("/final", exchange -> {
      exchange.sendResponseHeaders(200, 0);
      try (OutputStreamWriter writer = new OutputStreamWriter(exchange.getResponseBody())) {
        writer.write("foo");
      }
    });
    page.route("**/*", route -> {
      if (!route.request().url().equals(server.PREFIX + "/redirect_this")) {
        route.resume();
        return;
      }
      route.fulfill(new Route.FulfillOptions()
        .setStatus(301)
        .setHeaders(mapOf("location", "/empty.html")));
    });
    Object text = page.evaluate("async url => {\n" +
      "  const data = await fetch(url);\n" +
      "  return data.text();\n" +
      "}", server.PREFIX + "/redirect_this");
    assertEquals("", text);
  }

  @PlaywrightTest
  void shouldSupportCorsWithGET(Page page, Server server, BrowserName browserName) {
    page.navigate(server.EMPTY_PAGE);
    page.route("**/cars*", route -> {
      Map<String, String> headers = new HashMap<>();
      headers.put("access-control-allow-origin", route.request().url().endsWith("allow") ? "*" : "none");
      route.fulfill(new Route.FulfillOptions()
        .setStatus(200)
        .setContentType("application/json")
        .setHeaders(headers)
        .setBody("[\"electric\",\"gas\"]"));


    });
    {
      // Should succeed
      Object resp = page.evaluate("async () => {\n" +
        "  const response = await fetch('https://example.com/cars?allow', { mode: 'cors' });\n" +
        "  return response.json();\n" +
        "}");
      assertEquals(asList("electric", "gas"), resp);
    }
    {
      // Should be rejected
      PlaywrightException e = assertThrows(PlaywrightException.class, () -> {
        page.evaluate("async () => {\n" +
          "  const response = await fetch('https://example.com/cars?reject', { mode: 'cors' });\n" +
          "  return response.json();\n" +
          "}");
      });
      if (browserName == CHROMIUM) {
        assertTrue(e.getMessage().contains("Failed"), e.getMessage());
      } else if (browserName == WEBKIT) {
        assertTrue(e.getMessage().contains("TypeError"), e.getMessage());
      } else if (browserName == FIREFOX) {
        assertTrue(e.getMessage().contains("NetworkError"), e.getMessage());
      }
    }
  }

  @PlaywrightTest
  @DisabledOnBrowser(value = CHROMIUM, reason = "https://github.com/microsoft/playwright/issues/6016")
  void shouldSupportCorsWithPOST(Page page, Server server) {
    page.navigate(server.EMPTY_PAGE);
    page.route("**/cars", route -> {
      route.fulfill(new Route.FulfillOptions()
        .setStatus(200)
        .setContentType("application/json")
        .setHeaders(mapOf("Access-Control-Allow-Origin", "*"))
        .setBody("[\"electric\",\"gas\"]"));
    });
    Object resp = page.evaluate("async () => {\n" +
      "  const response = await fetch('https://example.com/cars', {\n" +
      "    method: 'POST',\n" +
      "    headers: { 'Content-Type': 'application/json' },\n" +
      "    mode: 'cors',\n" +
      "    body: JSON.stringify({ 'number': 1 })\n" +
      "  });\n" +
      "  return response.json();\n" +
      "}");
    assertEquals(asList("electric", "gas"), resp);
  }

  @PlaywrightTest
  @DisabledOnBrowser(value = CHROMIUM, reason = "https://github.com/microsoft/playwright/issues/6016")
  void shouldSupportCorsWithCredentials(Page page, Server server) {
    page.navigate(server.EMPTY_PAGE);
    page.route("**/cars", route -> {
      route.fulfill(new Route.FulfillOptions()
        .setStatus(200)
        .setContentType("application/json")
        .setHeaders(mapOf("Access-Control-Allow-Origin", server.PREFIX,
                                   "Access-Control-Allow-Credentials", "true"))
        .setBody("[\"electric\",\"gas\"]"));
    });
    Object resp = page.evaluate("async () => {\n" +
      "  const response = await fetch('https://example.com/cars', {\n" +
      "    method: 'POST',\n" +
      "    headers: { 'Content-Type': 'application/json' },\n" +
      "    mode: 'cors',\n" +
      "    body: JSON.stringify({ 'number': 1 }),\n" +
      "    credentials: 'include'\n" +
      "  });\n" +
      "  return response.json();\n" +
      "}");
    assertEquals(asList("electric", "gas"), resp);
  }

  @PlaywrightTest
  void shouldRejectCorsWithDisallowedCredentials(Page page, Server server) {
    page.navigate(server.EMPTY_PAGE);
    page.route("**/cars", route -> {
      route.fulfill(new Route.FulfillOptions()
        .setStatus(200)
        .setContentType("application/json")
        // Should fail without this line below!
        // "Access-Control-Allow-Credentials": "true"
        .setHeaders(mapOf("Access-Control-Allow-Origin", server.PREFIX))
        .setBody("[\"electric\",\"gas\"]"));
    });
    PlaywrightException e = assertThrows(PlaywrightException.class, () -> {
      page.evaluate("async () => {\n" +
        "  const response = await fetch('https://example.com/cars', {\n" +
        "    method: 'POST',\n" +
        "    headers: { 'Content-Type': 'application/json' },\n" +
        "    mode: 'cors',\n" +
        "    body: JSON.stringify({ 'number': 1 }),\n" +
        "    credentials: 'include'\n" +
        "  });\n" +
        "  return response.json();\n" +
        "}");
    });
  }

  @PlaywrightTest
  @DisabledOnBrowser(value = CHROMIUM, reason = "https://github.com/microsoft/playwright/issues/6016")
  void shouldSupportCorsForDifferentMethods(Page page, Server server) {
    page.navigate(server.EMPTY_PAGE);
    page.route("**/cars", route -> {
      route.fulfill(new Route.FulfillOptions()
        .setStatus(200)
        .setContentType("application/json")
        .setHeaders(mapOf("Access-Control-Allow-Origin", "*"))
        .setBody("[\"" + route.request().method() + "\",\"electric\",\"gas\"]"));
    });
    // First POST
    {
      Object resp = page.evaluate("async () => {\n" +
        "  const response = await fetch('https://example.com/cars', {\n" +
        "    method: 'POST',\n" +
        "    headers: { 'Content-Type': 'application/json' },\n" +
        "    mode: 'cors',\n" +
        "    body: JSON.stringify({ 'number': 1 })\n" +
        "  });\n" +
        "  return response.json();\n" +
        "}");
      assertEquals(asList("POST", "electric", "gas"), resp);
    }
    // Then DELETE
    {
      Object resp = page.evaluate("async () => {\n" +
        "  const response = await fetch('https://example.com/cars', {\n" +
        "    method: 'DELETE',\n" +
        "    headers: {},\n" +
        "    mode: 'cors',\n" +
        "    body: ''\n" +
        "  });\n" +
        "  return response.json();\n" +
        "}");
      assertEquals(asList("DELETE", "electric", "gas"), resp);
    }
  }

  @PlaywrightTest
  void shouldSupportTheTimesParameterWithRouteMatching(Page page, Server server) {
    int[] intercepted = {0};
    page.route("**/empty.html", route -> {
      ++intercepted[0];
      route.resume();
    }, new Page.RouteOptions().setTimes(1));
    page.navigate(server.EMPTY_PAGE);
    page.navigate(server.EMPTY_PAGE);
    page.navigate(server.EMPTY_PAGE);
    assertEquals(1, intercepted[0]);
  }

  @PlaywrightTest
  void shouldAddAccessControlAllowOriginByDefaultWhenFulfill(Page page, Server server) {
    page.navigate(server.EMPTY_PAGE);
    page.route("**/cars", route -> {
      route.fulfill(new Route.FulfillOptions()
        .setContentType("application/json")
        .setStatus(200)
        .setBody("[\"electric\",\"gas\"]"));
    });

    Response response = page.waitForResponse("https://example.com/cars", () -> {
      Object result = page.evaluate("async () => {\n" +
        "      const response = await fetch('https://example.com/cars', {\n" +
        "        method: 'POST',\n" +
        "        headers: { 'Content-Type': 'application/json' },\n" +
        "        mode: 'cors',\n" +
        "        body: JSON.stringify({ 'number': 1 })\n" +
        "      });\n" +
        "      return response.text();\n" +
        "    }");
      assertEquals("[\"electric\",\"gas\"]", result);
    });
    assertEquals(server.PREFIX, response.headerValue("Access-Control-Allow-Origin"));
  }

  @PlaywrightTest
  void shouldChainFallbackWDynamicURL(Page page, Server server) {
    List<Integer> intercepted = new ArrayList<>();
    page.route("**/bar", route -> {
      intercepted.add(1);
      route.fallback(new Route.FallbackOptions().setUrl(server.EMPTY_PAGE));
    });
    page.route("**/foo", route -> {
      intercepted.add(2);
      route.fallback(new Route.FallbackOptions().setUrl("http://localhost/bar"));
    });

    page.route("**/empty.html", route -> {
      intercepted.add(3);
      route.fallback(new Route.FallbackOptions().setUrl("http://localhost/foo"));
    });

    page.navigate(server.EMPTY_PAGE);
    assertEquals(asList(3, 2, 1), intercepted);
  }

  @PlaywrightTest
  void shouldAllowToCallRouteAsynchronously(Page page, Server server) {
    page.navigate(server.EMPTY_PAGE);
    Route[] route = new Route[] { null };
    page.route("**/cars", r -> {
      route[0] = r;
    });
    page.evaluate("async () => {\n" +
      "      window.didReceiveResponse = false;\n" +
      "      window.pendingFetch = fetch('/cars', {\n" +
      "        method: 'POST',\n" +
      "        headers: { 'Content-Type': 'application/json' },\n" +
      "        mode: 'cors',\n" +
      "        body: JSON.stringify({ 'number': 1 })\n" +
      "      }).then(r => { window.didReceiveResponse = true; return r; });\n" +
      "    }");
    while (route[0] == null) {
      page.waitForTimeout(10);
    }
    assertNotNull(route[0]);
    page.waitForTimeout(1000); // Allow some time for didReceiveResponse to be updated.
    assertEquals(false, page.evaluate("window.didReceiveResponse"));
    route[0].fulfill(new Route.FulfillOptions()
      .setContentType("text/plain")
      .setStatus(200)
      .setBody("Hi!"));
    Object response = page.evaluate("async () => (await pendingFetch).text()\n");
    assertEquals("Hi!", response);
  }

  @PlaywrightTest
  void shouldResumeIfFallbackIsCalledAsynchronously(Page page, Server server) {
    page.navigate(server.EMPTY_PAGE);
    Route[] route = new Route[] { null };
    page.route("**/simple.json", r -> {
      route[0] = r;
    });
    page.evaluate("async () => {\n" +
      "      window.didReceiveResponse = false;\n" +
      "      window.pendingFetch = fetch('" + server.PREFIX + "/simple.json', {\n" +
      "        method: 'POST',\n" +
      "        headers: { 'Content-Type': 'application/json' },\n" +
      "        mode: 'cors',\n" +
      "        body: JSON.stringify({ 'number': 1 })\n" +
      "      }).then(r => { window.didReceiveResponse = true; return r; });\n" +
      "    }");
    while (route[0] == null) {
      page.waitForTimeout(10);
    }
    assertNotNull(route[0]);
    page.waitForTimeout(1000); // Allow some time for didReceiveResponse to be updated.
    assertEquals(false, page.evaluate("window.didReceiveResponse"));
    route[0].fallback();
    Object response = page.evaluate("async () => (await pendingFetch).text()\n");
    assertEquals("{\"foo\": \"bar\"}\n", response);
  }

  @PlaywrightTest
  void shouldContinueIfAllHandlersCalledFallback(Page page, BrowserContext context, Server server) {
    List<Integer> intercepted = new ArrayList<>();
    Predicate<String> predicate = r -> true;
    page.route(predicate, route -> {
      intercepted.add(1);
      route.fallback();
    });
    context.route(predicate, route -> {
      intercepted.add(2);
      route.fallback();
    });
    page.navigate(server.EMPTY_PAGE);
    assertEquals(asList(1, 2), intercepted);
  }
}
