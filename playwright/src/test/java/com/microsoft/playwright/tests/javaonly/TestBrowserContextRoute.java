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
import org.junit.jupiter.api.Disabled;

import java.util.concurrent.ExecutionException;

import static org.junit.jupiter.api.Assertions.*;

public class TestBrowserContextRoute {

  @PlaywrightTest
  void shouldNotSwallowExceptionsInRoute(Page page, BrowserContext context, Server server) throws ExecutionException, InterruptedException {
    context.route("**/empty.html", route -> {
      throw new RuntimeException("My Exception");
    });

    RuntimeException e = assertThrows(RuntimeException.class, () -> page.navigate(server.EMPTY_PAGE));
    assertTrue(e.getMessage().contains("My Exception"), e.getMessage());
  }

  @PlaywrightTest
  @Disabled("Conflicts with https://github.com/microsoft/playwright-java/pull/680")
  void shouldNotSwallowExceptionsInFulfill(Page page, Playwright playwright, Server server) throws ExecutionException, InterruptedException {
    APIRequestContext request = playwright.request().newContext();
    APIResponse response = request.get(server.EMPTY_PAGE);
    response.dispose();
    page.route("**/*", route -> {
      // Fulfilling with dsiposed response will lead to a server-side exception.
      route.fulfill(new Route.FulfillOptions().setResponse(response));
    });
    PlaywrightException e = assertThrows(PlaywrightException.class, () -> page.navigate(server.EMPTY_PAGE));
    assertTrue(e.getMessage().contains("Fetch response has been disposed"), e.getMessage());
  }

  @PlaywrightTest
  @Disabled("Conflicts with https://github.com/microsoft/playwright-java/pull/680")
  void shouldNotSwallowExceptionsInResume(Page page, Server server) throws ExecutionException, InterruptedException {
    page.route("**/*", route -> {
      route.resume(new Route.ResumeOptions().setUrl("file:///tmp"));
    });
    PlaywrightException e = assertThrows(PlaywrightException.class, () -> page.navigate(server.EMPTY_PAGE));
    assertTrue(e.getMessage().contains("New URL must have same protocol as overridden URL"), e.getMessage());
  }

}
