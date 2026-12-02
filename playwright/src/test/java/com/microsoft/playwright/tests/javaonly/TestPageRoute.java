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

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.regex.Pattern;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.*;

public class TestPageRoute {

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
