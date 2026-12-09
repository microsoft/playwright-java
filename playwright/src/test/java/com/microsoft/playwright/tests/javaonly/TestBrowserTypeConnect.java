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
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import com.microsoft.playwright.fixtures.Fixture;
import com.microsoft.playwright.fixtures.PlaywrightTest;
import com.microsoft.playwright.fixtures.Scope;
import com.microsoft.playwright.fixtures.TestServer;
import com.microsoft.playwright.options.ConnectLaunchOptions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.io.TempDir;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import static com.microsoft.playwright.Utils.*;
import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.*;

public class TestBrowserTypeConnect {
  static Path FILE_TO_UPLOAD = Paths.get("src/test/resources/file-to-upload.txt");

  @Fixture(scope = Scope.WORKER)
  static BrowserServer browserServer(BrowserType browserType) {
    return BrowserServer.launch(browserType);
  }

  @Fixture(scope = Scope.WORKER)
  static Browser browser(BrowserType browserType, BrowserServer browserServer) {
    return browserType.connect(browserServer.wsEndpoint);
  }

  void shouldHandleExceptionsDuringConnect() {
    // This is an implementation detail test
  }

  @PlaywrightTest
  void shouldSerializeConnectLaunchOptionsWithoutMutatingHeaders(BrowserType browserType, TestServer server) throws Exception {
    BrowserType.ConnectOptions options = new BrowserType.ConnectOptions()
      .setLaunchOptions(new ConnectLaunchOptions().setArgs(asList("--name=\u00e9\ud83d\ude00"))
        .setDownloadsPath(Paths.get("downloads-\u00e9")).setIgnoreAllDefaultArgs(true));
    CompletableFuture<TestServer.Request> request = server.waitForWebSocketConnectionRequest();
    server.onceWebSocketConnection(ws -> ws.close());
    assertThrows(PlaywrightException.class, () -> browserType.connect("ws://localhost:" + server.PORT + "/ws", options));
    String header = request.get().headers.get("x-playwright-launch-options");
    assertTrue(header.chars().allMatch(c -> c < 0x7f));
    JsonObject launchOptions = JsonParser.parseString(header).getAsJsonObject();
    assertEquals("--name=\u00e9\ud83d\ude00", launchOptions.getAsJsonArray("args").get(0).getAsString());
    assertEquals("downloads-\u00e9", launchOptions.get("downloadsPath").getAsString());
    assertTrue(launchOptions.get("ignoreAllDefaultArgs").getAsBoolean());
    assertNull(options.headers);

    Map<String, String> headers = Collections.singletonMap("x-playwright-launch-options", "{\"headless\":true}");
    options.setHeaders(headers);
    CompletableFuture<TestServer.Request> overriddenRequest = server.waitForWebSocketConnectionRequest();
    server.onceWebSocketConnection(ws -> ws.close());
    assertThrows(PlaywrightException.class, () -> browserType.connect("ws://localhost:" + server.PORT + "/ws", options));
    assertEquals(headers.get("x-playwright-launch-options"), overriddenRequest.get().headers.get("x-playwright-launch-options"));
    assertSame(headers, options.headers);
  }

  @PlaywrightTest
  void shouldRejectNavigationWhenBrowserCloses(BrowserType browserType, Server server, BrowserServer browserServer) {
    Browser remote = browserType.connect(browserServer.wsEndpoint);
    Page page = remote.newPage();

    server.setRoute("/one-style.css", r -> {});
    page.onRequest(r -> remote.close());
    PlaywrightException e = assertThrows(PlaywrightException.class, () -> {
      page.navigate(server.PREFIX + "/one-style.html", new Page.NavigateOptions().setTimeout(60000));
    });
    assertTrue(e.getMessage().contains("Browser has been closed"));
  }

  @PlaywrightTest
  void shouldKeepCloseReasonInNetworkWaiterAndNotThrowOnOffAfterDisconnect(BrowserType browserType, Server server, BrowserServer browserServer) {
    Browser remote = browserType.connect(browserServer.wsEndpoint);
    Page page = remote.newPage();

    PlaywrightException e = assertThrows(PlaywrightException.class, () -> {
      page.waitForRequest(server.EMPTY_PAGE, () -> remote.close(new Browser.CloseOptions().setReason("custom reason")));
    });
    assertTrue(e.getMessage().contains("custom reason"), e.getMessage());

    Consumer<Request> listener = r -> {};
    page.onRequest(listener);
    page.offRequest(listener);
  }

  @PlaywrightTest
  void shouldSupportTracingOverWebSocket(Browser browser, BrowserContext context, Server server, @TempDir Path tempDir) throws IOException {
    assertEquals(asList(context), browser.contexts());

    Page page = context.newPage();
    context.tracing().start(new Tracing.StartOptions().setName("test")
      .setScreenshots(true).setSnapshots(true));
    page.navigate(server.EMPTY_PAGE);
    page.setContent("<button>Click</button>");
    page.click("'Click'");
    page.close();
    Path traceFile = tempDir.resolve("trace.zip");
    context.tracing().stop(new Tracing.StopOptions().setPath(traceFile));

    assertTrue(Files.exists(traceFile));
    assertTrue(Files.size(traceFile) > 0);
  }

  @PlaywrightTest
  void shouldRecordTraceWithSources(Page page, BrowserContext context, Server server, @TempDir Path tmpDir) throws IOException {
    Assumptions.assumeTrue(System.getenv("PLAYWRIGHT_JAVA_SRC") != null, "PLAYWRIGHT_JAVA_SRC must point to the directory containing this test source.");
    context.tracing().start(new Tracing.StartOptions().setSources(true));
    page.navigate(server.EMPTY_PAGE);
    page.setContent("<button>Click</button>");
    page.click("'Click'");
    Path trace = tmpDir.resolve("trace1.zip");
    context.tracing().stop(new Tracing.StopOptions().setPath(trace));

    Map<String, byte[]> entries = parseZip(trace);
    Map<String, byte[]> sources = entries.entrySet().stream().filter(e -> e.getKey().startsWith("src/")).collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    assertEquals(1, sources.size());

    String path = getClass().getName().replace('.', File.separatorChar);
    Path sourceFile = Paths.get(System.getenv("PLAYWRIGHT_JAVA_SRC"), path + ".java");
    byte[] thisFile = Files.readAllBytes(sourceFile);
    assertEquals(new String(thisFile, UTF_8), new String(sources.values().iterator().next(), UTF_8));
  }

}
