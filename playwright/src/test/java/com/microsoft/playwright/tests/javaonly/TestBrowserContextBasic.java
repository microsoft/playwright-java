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
import com.microsoft.playwright.fixtures.PlaywrightTest;
import org.junit.jupiter.api.Tag;

import java.io.OutputStreamWriter;
import java.util.ArrayList;
import java.util.List;

import static com.microsoft.playwright.Utils.verifyViewport;
import static com.microsoft.playwright.fixtures.BrowserName.FIREFOX;
import static com.microsoft.playwright.fixtures.BrowserName.WEBKIT;
import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.*;

@Tag("smoke")
public class TestBrowserContextBasic {
  @PlaywrightTest
  void shouldCreateNewContext(Browser browser) {
    assertEquals(0, browser.contexts().size());
    BrowserContext context = browser.newContext();
    assertEquals(1, browser.contexts().size());
    assertTrue(browser.contexts().indexOf(context) != -1);
    assertEquals(context.browser(), browser);
    context.close();
    assertEquals(0, browser.contexts().size());
    assertEquals(context.browser(), browser);
  }

  @PlaywrightTest
  void windowOpenShouldUseParentTabContext(Browser browser, Server server) {
    BrowserContext context = browser.newContext();
    Page page = context.newPage();
    page.navigate(server.EMPTY_PAGE);
    Page popup = page.waitForPopup(() -> page.evaluate("url => window.open(url)", server.EMPTY_PAGE));
    assertEquals(context, popup.context());
    context.close();
  }

  @PlaywrightTest
  void shouldIsolateLocalStorageAndCookies(Browser browser, Server server) {
    // Create two incognito contexts.
    BrowserContext context1 = browser.newContext();
    BrowserContext context2 = browser.newContext();
    assertEquals(0, context1.pages().size());
    assertEquals(0, context2.pages().size());

    // Create a page in first incognito context.
    Page page1 = context1.newPage();
    page1.navigate(server.EMPTY_PAGE);
    page1.evaluate("() => {\n" +
      "  localStorage.setItem('name', 'page1');\n" +
      "  document.cookie = 'name=page1';\n" +
      "}");

    assertEquals(1, context1.pages().size());
    assertEquals(0, context2.pages().size());

    // Create a page in second incognito context.
    Page page2 = context2.newPage();
    page2.navigate(server.EMPTY_PAGE);
    page2.evaluate("() => {\n" +
      "  localStorage.setItem('name', 'page2');\n" +
      "  document.cookie = 'name=page2';\n" +
      "}");

    assertEquals(1, context1.pages().size());
    assertEquals(1, context2.pages().size());
    assertEquals(page1, context1.pages().get(0));
    assertEquals(page2, context2.pages().get(0));

    // Make sure pages don"t share localstorage or cookies.
    assertEquals("page1", page1.evaluate("() => localStorage.getItem('name')"));
    assertEquals("name=page1", page1.evaluate("() => document.cookie"));
    assertEquals("page2", page2.evaluate("() => localStorage.getItem('name')"));
    assertEquals("name=page2", page2.evaluate("() => document.cookie"));

    // Cleanup contexts.
    context1.close();
    context2.close();

    assertEquals(0, browser.contexts().size());
  }

  @PlaywrightTest
  void shouldPropagateDefaultViewportToThePage(Browser browser) {
    BrowserContext context = browser.newContext(new Browser.NewContextOptions().setViewportSize(456, 789));
    Page page = context.newPage();
    verifyViewport(page, 456, 789);
    context.close();
  }

  void shouldMakeACopyOfDefaultViewport() {
    // Doesn't make sense in Java.
  }

  @PlaywrightTest
  void shouldRespectDeviceScaleFactor(Browser browser) {
    BrowserContext context = browser.newContext(new Browser.NewContextOptions().setDeviceScaleFactor(3.0));
    Page page = context.newPage();
    assertEquals(3, page.evaluate("window.devicePixelRatio"));
    context.close();
  }


  @PlaywrightTest
  void shouldNotAllowDeviceScaleFactorWithNullViewport(Browser browser) {
    PlaywrightException e = assertThrows(PlaywrightException.class, () -> {
      browser.newContext(new Browser.NewContextOptions().setDeviceScaleFactor(1.0).setViewportSize(null));
    });
    assertTrue(e.getMessage().contains("\"deviceScaleFactor\" option is not supported with null \"viewport\""));
  }

  @PlaywrightTest
  void shouldNotAllowIsMobileWithNullViewport(Browser browser) {
    PlaywrightException e = assertThrows(PlaywrightException.class, () -> {
      browser.newContext(new Browser.NewContextOptions().setIsMobile(true).setViewportSize(null));
    });
    assertTrue(e.getMessage().contains("\"isMobile\" option is not supported with null \"viewport\""));
  }

  @PlaywrightTest
  void closeShouldWorkForEmptyContext(Browser browser) {
    BrowserContext context = browser.newContext();
    context.close();
  }

  @PlaywrightTest
  void closeShouldAbortFutureEvent(Browser browser) {
    BrowserContext context = browser.newContext();
    PlaywrightException e = assertThrows(PlaywrightException.class, () -> {
      context.waitForPage(() -> context.close());
    });
    assertTrue(e.getMessage().contains("Target page, context or browser has been closed"), e.getMessage());
  }

  @PlaywrightTest
  void closeShouldBeCallableTwice(Browser browser) {
    BrowserContext context = browser.newContext();
    context.close();
    context.close();
    context.close();
  }

  @PlaywrightTest
  void shouldNotReportFramelessPagesOnError(Browser browser, Server server) {
    BrowserContext context = browser.newContext();
    Page page = context.newPage();
    server.setRoute("/empty.html", exchange -> {
      exchange.sendResponseHeaders(200, 0);
      try (OutputStreamWriter writer = new OutputStreamWriter(exchange.getResponseBody())) {
        writer.write("<a href='" + server.EMPTY_PAGE + "' target='_blank'>Click me</a>");
      } catch (RuntimeException e) {
        e.printStackTrace();
        throw e;
      }
    });
    Page[] popup = {null};
    context.onPage(page1 -> popup[0] = page1);
    page.navigate(server.EMPTY_PAGE);
    page.click("'Click me'");
    context.close();
    if (popup[0] != null) {
      // This races on Firefox :/
      assertTrue(popup[0].isClosed());
      assertNotNull(popup[0].mainFrame());
    }
  }

  @PlaywrightTest
  void shouldReturnAllOfThePages(Browser browser) {
    BrowserContext context = browser.newContext();
    Page page = context.newPage();
    Page second = context.newPage();
    List<Page> allPages = context.pages();
    assertEquals(2, allPages.size());
    assertTrue(allPages.contains(page));
    assertTrue(allPages.contains(second));
    context.close();
  }

  @PlaywrightTest
  void shouldCloseAllBelongingPagesOnceClosingContext(Browser browser) {
    BrowserContext context = browser.newContext();
    context.newPage();
    assertEquals(1, context.pages().size());
    context.close();
    assertEquals(0, context.pages().size());
  }

  @PlaywrightTest
  void shouldDisableJavascript(BrowserName browserName, Browser browser) {
    {
      BrowserContext context = browser.newContext(new Browser.NewContextOptions().setJavaScriptEnabled(false));
      Page page = context.newPage();
      page.navigate("data:text/html, <script>var something = 'forbidden'</script>");
      PlaywrightException e = assertThrows(PlaywrightException.class, () -> page.evaluate("something"));
      if (browserName == WEBKIT)
        assertTrue(e.getMessage().contains("Can\'t find variable: something"));
      else
        assertTrue(e.getMessage().contains("something is not defined"));
      context.close();
    }

    {
      BrowserContext context = browser.newContext();
      Page page = context.newPage();
      page.navigate("data:text/html, <script>var something = 'forbidden'</script>");
      assertEquals("forbidden", page.evaluate("something"));
      context.close();
    }
  }

  @PlaywrightTest
  void shouldBeAbleToNavigateAfterDisablingJavascript(Browser browser, Server server) {
    BrowserContext context = browser.newContext(new Browser.NewContextOptions().setJavaScriptEnabled(false));
    Page page = context.newPage();
    page.navigate(server.EMPTY_PAGE);
    context.close();
  }

  @PlaywrightTest
  void shouldWorkWithOfflineOption(BrowserName browserName, Browser browser, Server server) {
    BrowserContext context = browser.newContext(new Browser.NewContextOptions().setOffline(true));
    Page page = context.newPage();
    if (browserName == FIREFOX) {
      // Firefox navigates to an error page, and this navigation might conflict with the
      // next navigation we do in test.
      // So we need to wait for the navigation explicitly.
      boolean[] frameNavigated = { false };
      page.onFrameNavigated(frame -> frameNavigated[0] = true);
      assertThrows(PlaywrightException.class, () -> page.navigate(server.EMPTY_PAGE));
      page.waitForCondition(() -> frameNavigated[0], new Page.WaitForConditionOptions().setTimeout(10_000));
    } else {
      assertThrows(PlaywrightException.class, () -> page.navigate(server.EMPTY_PAGE));
    }
    context.setOffline(false);
    Response response = page.navigate(server.EMPTY_PAGE);
    assertEquals(200, response.status());
    context.close();
  }

  @PlaywrightTest
  void shouldEmulateNavigatorOnLine(Browser browser) {
    BrowserContext context = browser.newContext();
    Page page = context.newPage();
    assertEquals(true, page.evaluate("() => window.navigator.onLine"));
    context.setOffline(true);
    assertEquals(false, page.evaluate("() => window.navigator.onLine"));
    context.setOffline(false);
    assertEquals(true, page.evaluate("() => window.navigator.onLine"));
    context.close();
  }

  @PlaywrightTest
  void shouldWaitForCondition(Page page, BrowserContext context) {
    List<String> messages = new ArrayList<>();
    page.onConsoleMessage(m -> messages.add(m.text()));
    page.evaluate("setTimeout(() => {\n" +
      "  console.log('foo');\n" +
      "  console.log('bar');\n" +
      "}, 100);");
    context.waitForCondition(() -> messages.size() > 1);
    assertEquals(asList("foo", "bar"), messages);
  }

  @PlaywrightTest
  void waitForConditionTimeout(BrowserContext context) {
    PlaywrightException e = assertThrows(PlaywrightException.class,
      () -> context.waitForCondition(() -> false, new BrowserContext.WaitForConditionOptions().setTimeout(100)));
    assertTrue(e.getMessage().contains("Timeout"), e.getMessage());
  }

  @PlaywrightTest
  void waitForConditionPageClosed(BrowserContext context) {
    PlaywrightException e = assertThrows(PlaywrightException.class,
      () -> context.waitForCondition(() -> {
        context.close();
        return false;
      }));
    assertTrue(e.getMessage().contains("Target page, context or browser has been closed"), e.getMessage());
  }

  @PlaywrightTest
  void waitForConditionThatMayChangeToFalse(BrowserContext context) {
    int[] var = {0};
    context.waitForCondition(() -> ++var[0] == 1);
    assertEquals(1, var[0], "The predicate should be called only once.");
  }

  @PlaywrightTest
  void shouldPropagateCloseReasonToPendingActions(Browser browser) {
    BrowserContext context = browser.newContext();
    Page page = context.newPage();
    PlaywrightException e = assertThrows(PlaywrightException.class, () -> page.waitForPopup(() -> {
      context.close(new BrowserContext.CloseOptions().setReason("The reason."));
    }));
    assertTrue(e.getMessage().contains("The reason."), e.getMessage());
  }
}
