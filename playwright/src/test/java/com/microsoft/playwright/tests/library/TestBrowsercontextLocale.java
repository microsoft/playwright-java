/**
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

package com.microsoft.playwright.tests.library;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.ConsoleMessage;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.fixtures.BrowserName;
import com.microsoft.playwright.fixtures.Env;
import com.microsoft.playwright.fixtures.Fixme;
import com.microsoft.playwright.fixtures.PlaywrightTest;
import com.microsoft.playwright.fixtures.TestServer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.Parameter;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import static com.microsoft.playwright.fixtures.Utils.browserMajorVersion;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

/** Port of tests/library/browsercontext-locale.spec.ts. */
public class TestBrowsercontextLocale {
  @PlaywrightTest
  @DisplayName("LC-001 should affect accept-language header @smoke")
  void shouldAffectAcceptLanguageHeader(Browser browser, TestServer server, BrowserName browserName) throws Exception {
    BrowserContext context = browser.newContext(new Browser.NewContextOptions().setLocale("fr-CH"));
    Page page = context.newPage();
    CompletableFuture<TestServer.Request> requestFuture = server.waitForRequest("/empty.html");
    page.navigate(server.EMPTY_PAGE);
    TestServer.Request request = requestFuture.get();
    // WebKit on macOS reduces the language in the same way as Safari.
    String expected = browserName == BrowserName.WEBKIT && Env.isMac ? "fr-FR" : "fr-CH";
    assertEquals(expected, request.headers.get("accept-language").substring(0, 5));
    context.close();
  }

  @PlaywrightTest
  @DisplayName("LC-002 should affect navigator.language")
  void shouldAffectNavigatorLanguage(Browser browser) {
    BrowserContext context = browser.newContext(new Browser.NewContextOptions().setLocale("fr-FR"));
    Page page = context.newPage();
    assertEquals("fr-FR", page.evaluate("() => navigator.language"));
    context.close();
  }

  @PlaywrightTest
  @DisplayName("LC-003 should format number")
  void shouldFormatNumber(Browser browser, TestServer server) {
    {
      BrowserContext context = browser.newContext(new Browser.NewContextOptions().setLocale("en-US"));
      Page page = context.newPage();
      page.navigate(server.EMPTY_PAGE);
      assertEquals("1,000,000.5", page.evaluate("() => (1000000.50).toLocaleString()"));
      context.close();
    }
    {
      BrowserContext context = browser.newContext(new Browser.NewContextOptions().setLocale("fr-FR"));
      Page page = context.newPage();
      page.navigate(server.EMPTY_PAGE);
      assertEquals("1 000 000,5", page.evaluate("() => (1000000.50).toLocaleString().replace(/\\s/g, ' ')"));
      context.close();
    }
  }

  @PlaywrightTest
  @DisplayName("LC-004 should format date")
  void shouldFormatDate(Browser browser, TestServer server, BrowserName browserName) {
    {
      BrowserContext context = browser.newContext(new Browser.NewContextOptions().setLocale("en-US").setTimezoneId("America/Los_Angeles"));
      Page page = context.newPage();
      page.navigate(server.EMPTY_PAGE);
      String formatted = "Sat Nov 19 2016 10:12:34 GMT-0800 (Pacific Standard Time)";
      assertEquals(formatted, page.evaluate("() => new Date(1479579154987).toString()"));
      context.close();
    }
    {
      BrowserContext context = browser.newContext(new Browser.NewContextOptions().setLocale("de-DE").setTimezoneId("Europe/Berlin"));
      Page page = context.newPage();
      page.navigate(server.EMPTY_PAGE);
      String formatted = "Sat Nov 19 2016 19:12:34 GMT+0100 (Mitteleuropäische Normalzeit)";
      assertEquals(formatted, page.evaluate("() => new Date(1479579154987).toString()"));
      context.close();
    }
  }

  @PlaywrightTest
  @DisplayName("LC-005 should format number in popups")
  void shouldFormatNumberInPopups(Browser browser, TestServer server) {
    BrowserContext context = browser.newContext(new Browser.NewContextOptions().setLocale("fr-FR"));
    Page page = context.newPage();
    page.navigate(server.EMPTY_PAGE);

    Page popup = page.waitForPopup(() -> {
      page.evaluate("url => window.open(url)", server.PREFIX + "/formatted-number.html");
    });
    popup.waitForLoadState(com.microsoft.playwright.options.LoadState.DOMCONTENTLOADED);
    Object result = popup.evaluate("window[\"result\"]");
    assertEquals("1 000 000,5", result);
    context.close();
  }

  @PlaywrightTest
  @DisplayName("LC-006 should affect navigator.language in popups")
  void shouldAffectNavigatorLanguageInPopups(Browser browser, TestServer server) {
    BrowserContext context = browser.newContext(new Browser.NewContextOptions().setLocale("fr-FR"));
    Page page = context.newPage();
    page.navigate(server.EMPTY_PAGE);
    Page popup = page.waitForPopup(() -> {
      page.evaluate("url => window.open(url)", server.PREFIX + "/formatted-number.html");
    });
    popup.waitForLoadState(com.microsoft.playwright.options.LoadState.DOMCONTENTLOADED);
    Object result = popup.evaluate("window.initialNavigatorLanguage");
    assertEquals("fr-FR", result);
    context.close();
  }

  @PlaywrightTest
  @DisplayName("LC-007 should work for multiple pages sharing same process")
  void shouldWorkForMultiplePagesSharingSameProcess(Browser browser, TestServer server) {
    BrowserContext context = browser.newContext(new Browser.NewContextOptions().setLocale("ru-RU"));
    Page page = context.newPage();
    page.navigate(server.EMPTY_PAGE);
    Page popup = page.waitForPopup(() -> {
      page.evaluate("url => { window.open(url); }", server.EMPTY_PAGE);
    });
    Page popup2 = popup.waitForPopup(() -> {
      popup.evaluate("url => { window.open(url); }", server.EMPTY_PAGE);
    });
    context.close();
  }

  @PlaywrightTest
  @DisplayName("LC-008 should be isolated between contexts")
  void shouldBeIsolatedBetweenContexts(Browser browser, TestServer server) {
    // it.slow()

    BrowserContext context1 = browser.newContext(new Browser.NewContextOptions().setLocale("en-US"));
    // By default firefox limits number of child web processes to 8.
    for (int i = 0; i < 8; i++)
      context1.newPage();

    BrowserContext context2 = browser.newContext(new Browser.NewContextOptions().setLocale("ru-RU"));
    Page page2 = context2.newPage();

    String localeNumber = "() => (1000000.50).toLocaleString()";
    List<Object> numbers = new ArrayList<>();
    for (Page page : context1.pages())
      numbers.add(page.evaluate(localeNumber));

    numbers.forEach(value -> assertEquals("1,000,000.5", value));
    assertEquals("1 000 000,5", page2.evaluate(localeNumber));

    context1.close();
    context2.close();
  }

  private static Object getContextLocale(BrowserContext context) {
    Page page = context.newPage();
    return page.evaluate("() => (new Intl.NumberFormat()).resolvedOptions().locale");
  }

  @PlaywrightTest
  @DisplayName("LC-009 should not change default locale in another context")
  void shouldNotChangeDefaultLocaleInAnotherContext(Browser browser) {
    Object defaultLocale;
    {
      BrowserContext context = browser.newContext();
      defaultLocale = getContextLocale(context);
      context.close();
    }
    String localeOverride = "es-MX".equals(defaultLocale) ? "de-DE" : "es-MX";
    {
      BrowserContext context = browser.newContext(new Browser.NewContextOptions().setLocale(localeOverride));
      assertEquals(localeOverride, getContextLocale(context));
      context.close();
    }
    {
      BrowserContext context = browser.newContext();
      assertEquals(defaultLocale, getContextLocale(context));
      context.close();
    }
  }

  @PlaywrightTest
  @DisplayName("LC-010 should propagate locale to workers")
  void shouldPropagateLocaleToWorkers(Browser browser, BrowserName browserName, TestServer server) throws Exception {
    // issue: https://github.com/microsoft/playwright/issues/43484
    BrowserContext context = browser.newContext(new Browser.NewContextOptions().setLocale("ru-RU"));
    Page page = context.newPage();
    page.navigate(server.EMPTY_PAGE);
    CompletableFuture<TestServer.Request> requestFuture = server.waitForRequest("/title.html");
    ConsoleMessage[] languagesHolder = new ConsoleMessage[1];
    ConsoleMessage msg = page.waitForConsoleMessage(new Page.WaitForConsoleMessageOptions().setPredicate(e -> e.text().startsWith("locale:")), () -> {
      languagesHolder[0] = page.waitForConsoleMessage(new Page.WaitForConsoleMessageOptions().setPredicate(e -> e.text().startsWith("languages:")), () -> {
        page.evaluate("url => new Worker(URL.createObjectURL(new Blob([`\n" +
          "  console.log(\"locale:\" + Intl.NumberFormat().resolvedOptions().locale);\n" +
          "  console.log(\"languages:\" + navigator.languages);\n" +
          "  fetch(${JSON.stringify(url)});\n" +
          "`], { type: 'application/javascript' })))", server.PREFIX + "/title.html");
      });
    });
    ConsoleMessage languages = languagesHolder[0];
    TestServer.Request request = requestFuture.get();
    if (browserName == BrowserName.WEBKIT) {
      // Webkit on Ubuntu is "ru-RU", and on other platforms is "ru"
      assertTrue(msg.text().contains("locale:ru"));
      assertTrue(languages.text().contains("languages:ru"));
    } else {
      assertEquals("locale:ru-RU", msg.text());
      assertEquals("languages:ru-RU", languages.text());
    }
    // WebKit on macOS reduces the language in the same way as Safari.
    if (browserName == BrowserName.WEBKIT && Env.isMac) {
      assertEquals("ru", request.headers.get("accept-language"));
    } else {
      assertTrue(request.headers.get("accept-language").contains("ru-RU"));
    }
    context.close();
  }

  @PlaywrightTest
  @DisplayName("LC-011 should affect Intl.DateTimeFormat().resolvedOptions().locale")
  void shouldAffectIntlDateTimeFormatResolvedOptionsLocale(Browser browser, TestServer server) {
    // issue: https://github.com/microsoft/playwright/issues/27802
    BrowserContext context = browser.newContext(new Browser.NewContextOptions().setLocale("en-GB"));
    Page page = context.newPage();
    page.navigate(server.EMPTY_PAGE);
    assertEquals("en-GB", page.evaluate("() => (new Intl.DateTimeFormat()).resolvedOptions().locale"));
    context.close();
  }

  @PlaywrightTest
  @DisplayName("LC-012 should send user Accept-Language header")
  void shouldSendUserAcceptLanguageHeader(Browser browser, TestServer server) throws Exception {
    // issue: https://github.com/microsoft/playwright/issues/23732
    BrowserContext context = browser.newContext(new Browser.NewContextOptions().setLocale("en-GB"));
    Page page = context.newPage();
    page.navigate(server.EMPTY_PAGE);
    {
      CompletableFuture<TestServer.Request> reqPromise = server.waitForRequest("/empty.html");
      page.evaluate("async url => {\n" +
        "  await fetch(url, {\n" +
        "    headers: {\n" +
        "      'Content-Type': 'application/json',\n" +
        "      'Accept-Language': 'de'\n" +
        "    },\n" +
        "  });\n" +
        "}", server.EMPTY_PAGE);
      TestServer.Request req = reqPromise.get();
      assertEquals("de", req.headers.get("accept-language"));
    }
    {
      CompletableFuture<TestServer.Request> reqPromise = server.waitForRequest("/empty.html");
      page.evaluate("async url => {\n" +
        "  await fetch(url, {\n" +
        "    headers: {\n" +
        "      'Content-Type': 'application/json'\n" +
        "    },\n" +
        "  });\n" +
        "}", server.EMPTY_PAGE);
      TestServer.Request req = reqPromise.get();
      assertTrue(req.headers.get("accept-language").contains("en-GB"));
    }
    context.close();
  }

  @PlaywrightTest
  @DisplayName("LC-013 should send Accept-Language header on WebSocket handshake")
  void shouldSendAcceptLanguageHeaderOnWebSocketHandshake(Browser browser, TestServer server, BrowserName browserName) throws Exception {
    assumeFalse(browserName == BrowserName.CHROMIUM && browserMajorVersion(browser) < 151, "fixme: Chromium before 151 sends the browser Accept-Language instead of the emulated locale on WebSocket handshake");
    // issue: https://github.com/microsoft/playwright/issues/23732

    BrowserContext context = browser.newContext(new Browser.NewContextOptions().setLocale("en-GB"));
    Page page = context.newPage();
    page.navigate(server.EMPTY_PAGE);
    CompletableFuture<TestServer.Request> reqPromise = server.waitForWebSocketConnectionRequest();
    page.evaluate("port => { new WebSocket(`ws://localhost:${port}/ws`); }", server.PORT);
    TestServer.Request req = reqPromise.get();
    assertTrue(req.headers.get("accept-language").contains("en-GB"));
    context.close();
  }

  @PlaywrightTest
  @DisplayName("LC-014 should send Accept-Language header on WebSocket handshake from a worker")
  void shouldSendAcceptLanguageHeaderOnWebSocketHandshakeFromAWorker(Browser browser, TestServer server, BrowserName browserName) throws Exception {
    assumeFalse(browserName == BrowserName.CHROMIUM && browserMajorVersion(browser) < 151, "fixme: Chromium before 151 sends the browser Accept-Language instead of the emulated locale on WebSocket handshake");
    // issue: https://github.com/microsoft/playwright/issues/13919

    BrowserContext context = browser.newContext(new Browser.NewContextOptions().setLocale("en-GB"));
    Page page = context.newPage();
    page.navigate(server.EMPTY_PAGE);
    CompletableFuture<TestServer.Request> reqPromise = server.waitForWebSocketConnectionRequest();
    page.evaluate("port => {\n" +
      "  const code = `new WebSocket(${JSON.stringify(`ws://localhost:${port}/ws`)});`;\n" +
      "  new Worker(URL.createObjectURL(new Blob([code], { type: 'text/javascript' })));\n" +
      "}", server.PORT);
    TestServer.Request req = reqPromise.get();
    assertTrue(req.headers.get("accept-language").contains("en-GB"));
    context.close();
  }

  private static Stream<Arguments> stockLocales() {
    return Arrays.stream(new String[][][]{
      {{"en-US", "USD"},
        {"en-US,en;q=0.9", "en-US", "en-US", "$1,234,567.89"},
        {"en-US,en;q=0.9", "en-US", "en-US", "$1,234,567.89"},
        {"en-US,en;q=0.9", "en-US", "en-US", "$1,234,567.89"}},
      {{"en-GB", "GBP"},
        {"en-GB,en-US;q=0.9,en;q=0.8", "en-GB", "en-GB", "\u00a31,234,567.89"},
        {"en-GB,en;q=0.9", "en-GB", "en-GB", "\u00a31,234,567.89"},
        {"en-GB,en;q=0.9", "en-GB", "en-GB", "\u00a31,234,567.89"}},
      {{"de-CH", "CHF"},
        {"de-DE,de;q=0.9,en-US;q=0.8,en;q=0.7", "de-DE", "de", "1.234.567,89 CHF"},
        {"de,en-US;q=0.9,en;q=0.8", "de", "de-CH", "CHF 1'234'567.89"},
        {"de-DE,de;q=0.9", "de-DE", "de-DE", "1.234.567,89 CHF"}},
      {{"fr-CA", "CAD"},
        {"fr-FR,fr;q=0.9,en-US;q=0.8,en;q=0.7", "fr-FR", "fr", "1 234 567,89 $CA"},
        {"fr,fr-FR;q=0.9,en-US;q=0.8,en;q=0.7", "fr", "fr-CA", "1 234 567,89 $"},
        {"fr-CA,fr;q=0.9", "fr-CA", "fr-CA", "1 234 567,89 $"}},
      {{"pt-BR", "BRL"},
        {"pt-BR,pt;q=0.9,en-US;q=0.8,en;q=0.7", "pt-BR", "pt-BR", "R$ 1.234.567,89"},
        {"pt-BR,pt;q=0.9,en-US;q=0.8,en;q=0.7", "pt-BR", "pt-BR", "R$ 1.234.567,89"},
        {"pt-BR,pt;q=0.9", "pt-BR", "pt-BR", "R$ 1.234.567,89"}},
      {{"ru-RU", "RUB"},
        {"ru-RU,ru;q=0.9,en-US;q=0.8,en;q=0.7", "ru-RU", "ru", "1 234 567,89 \u20bd"},
        {"ru-RU,ru;q=0.9,en-US;q=0.8,en;q=0.7", "ru-RU", "ru-RU", "1 234 567,89 \u20bd"},
        {"ru", "ru", "ru", "1 234 567,89 \u20bd"}},
      {{"ja-JP", "JPY"},
        {"ja,en-US;q=0.9,en;q=0.8", "ja", "ja", "\u00a51,234,568"},
        {"ja,en-US;q=0.9,en;q=0.8", "ja", "ja-JP", "\u00a51,234,568"},
        {"ja", "ja", "ja", "\u00a51,234,568"}},
      {{"zh-CN", "CNY"},
        {"zh-CN,zh;q=0.9", "zh-CN", "zh-CN", "\u00a51,234,567.89"},
        {"zh-CN,zh;q=0.9,zh-TW;q=0.8,zh-HK;q=0.7,en-US;q=0.6,en;q=0.5", "zh-CN", "zh-Hans-CN", "\u00a51,234,567.89"},
        {"zh-CN,zh-Hans;q=0.9", "zh-CN", "zh-CN", "\u00a51,234,567.89"}},
      {{"zh-Hans-CN", "CNY"},
        {"zh-CN,zh;q=0.9", "zh-CN", "zh-CN", "\u00a51,234,567.89"},
        {"zh-CN,zh;q=0.9,zh-TW;q=0.8,zh-HK;q=0.7,en-US;q=0.6,en;q=0.5", "zh-CN", "zh-Hans-CN", "\u00a51,234,567.89"},
        {"zh-CN,zh-Hans;q=0.9", "zh-CN", "zh-CN", "\u00a51,234,567.89"}},
      {{"ar-EG", "EGP"},
        {"ar,en-US;q=0.9,en;q=0.8", "ar", "ar", "1,234,567.89 \u062c.\u0645."},
        {"ar,en-US;q=0.9,en;q=0.8", "ar", "ar-EG", "\u0661\u066c\u0662\u0663\u0664\u066c\u0665\u0666\u0667\u066b\u0668\u0669 \u062c.\u0645."},
        {"ar", "ar", "ar", "1,234,567.89 \u062c.\u0645."}},
    }).map(stock -> Arguments.of((Object) stock));
  }

  private static String normalizeCurrency(String text) {
    return text.replaceAll("[\u00a0\u202f]", " ").replaceAll("[\u061c\u200e\u200f]", "")
      .replace('\u2019', '\'').replace('\uffe5', '\u00a5');
  }

  @Nested
  @ParameterizedClass
  @MethodSource("com.microsoft.playwright.tests.library.TestBrowsercontextLocale#stockLocales")
  class StockLocales {
    @Parameter
    String[][] stock;

    String[] expected(BrowserName browserName) {
      return stock[browserName == BrowserName.CHROMIUM ? 1 : browserName == BrowserName.FIREFOX ? 2 : 3];
    }

    @PlaywrightTest
    @DisplayName("LC-015 should send the same Accept-Language header as the stock browser for ${locale}")
    void shouldSendTheSameAcceptLanguageHeaderAsTheStockBrowserForLocale(Browser browser, TestServer server, BrowserName browserName) throws Exception {
      assumeFalse(browserName == BrowserName.WEBKIT, "fixme: Only the emulated locale is sent, Safari reduces it and adds the fallback languages");
      assumeFalse(browserName == BrowserName.CHROMIUM || browserName == BrowserName.FIREFOX, "fail: Only the emulated locale is sent, without the fallback languages");
      BrowserContext context = browser.newContext(new Browser.NewContextOptions().setLocale(stock[0][0]));
      Page page = context.newPage();
      CompletableFuture<TestServer.Request> request = server.waitForRequest("/empty.html");
      page.navigate(server.EMPTY_PAGE);
      assertEquals(expected(browserName)[0], request.get().headers.get("accept-language"));
      context.close();
    }

    @PlaywrightTest
    @DisplayName("LC-016 should have the same navigator.language as the stock browser for ${locale}")
    void shouldHaveTheSameNavigatorLanguageAsTheStockBrowserForLocale(Browser browser, BrowserName browserName) {
      String locale = stock[0][0];
      assumeFalse(browserName == BrowserName.WEBKIT && !Env.isMac, "fixme: The emulated locale is not reduced in the same way as in Safari");
      assumeFalse((browserName == BrowserName.CHROMIUM || browserName == BrowserName.FIREFOX)
        && Arrays.asList("de-CH", "fr-CA", "ja-JP", "zh-Hans-CN", "ar-EG").contains(locale), "fail: The emulated locale is used as is");
      BrowserContext context = browser.newContext(new Browser.NewContextOptions().setLocale(locale));
      Page page = context.newPage();
      assertEquals(expected(browserName)[1], page.evaluate("() => navigator.language"));
      context.close();
    }

    @PlaywrightTest
    @DisplayName("LC-017 should have the same default Intl locale as the stock browser for ${locale}")
    void shouldHaveTheSameDefaultIntlLocaleAsTheStockBrowserForLocale(Browser browser, BrowserName browserName) {
      String locale = stock[0][0];
      assumeFalse(browserName == BrowserName.WEBKIT && !Env.isMac, "fixme: The emulated locale is not reduced in the same way as in Safari");
      assumeFalse(browserName == BrowserName.CHROMIUM && Arrays.asList("de-CH", "fr-CA", "ru-RU", "ja-JP", "zh-Hans-CN", "ar-EG").contains(locale),
        "fail: Chrome uses its UI language");
      BrowserContext context = browser.newContext(new Browser.NewContextOptions().setLocale(locale));
      Page page = context.newPage();
      Map<?, ?> result = (Map<?, ?>) page.evaluate("currency => ({\n" +
        "  intl: new Intl.NumberFormat().resolvedOptions().locale,\n" +
        "  formatted: new Intl.NumberFormat(undefined, { style: 'currency', currency }).format(1234567.891),\n" +
        "})", stock[0][1]);
      assertEquals(expected(browserName)[2], result.get("intl"));
      assertEquals(expected(browserName)[3], normalizeCurrency((String) result.get("formatted")));
      context.close();
    }
  }
}
