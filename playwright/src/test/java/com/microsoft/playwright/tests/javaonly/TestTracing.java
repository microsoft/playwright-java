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
import com.microsoft.playwright.fixtures.Env;
import com.microsoft.playwright.fixtures.PlaywrightTest;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.Location;
import com.microsoft.playwright.options.MouseButton;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.*;

public class TestTracing {
  @PlaywrightTest
  void shouldCollectTrace1(Page page, BrowserContext context, BrowserType browserType, Server server, @TempDir Path tempDir) throws Exception {
    context.tracing().start(new Tracing.StartOptions().setName("test")
      .setScreenshots(true).setSnapshots(true));
    page.navigate(server.EMPTY_PAGE);
    page.setContent("<button>Click</button>");
    page.click("'Click'");
    page.close();
    Path traceFile = tempDir.resolve("trace.zip");
    context.tracing().stop(new Tracing.StopOptions().setPath(traceFile));

    assertTrue(Files.exists(traceFile));
    TraceViewerPage.showTraceViewer(browserType, traceFile, traceViewer -> {
      assertThat(traceViewer.actionTitles()).hasText(new Pattern[] {
        Pattern.compile("Navigate.*/empty.html"),
        Pattern.compile("Set content"),
        Pattern.compile("Click"),
        Pattern.compile("Close")
      });
    });
  }

  @PlaywrightTest
  void shouldCollectTwoTraces(Page page, BrowserContext context, BrowserType browserType, Server server, @TempDir Path tempDir) throws Exception {
    context.tracing().start(new Tracing.StartOptions().setName("test1")
      .setScreenshots(true).setSnapshots(true));
    page.navigate(server.EMPTY_PAGE);
    page.setContent("<button>Click</button>");
    page.click("'Click'");
    Path traceFile1 = tempDir.resolve("trace1.zip");
    context.tracing().stop(new Tracing.StopOptions().setPath(traceFile1));

    context.tracing().start(new Tracing.StartOptions().setName("test2")
      .setScreenshots(true).setSnapshots(true));
    page.dblclick("'Click'");
    page.close();
    Path traceFile2 = tempDir.resolve("trace2.zip");
    context.tracing().stop(new Tracing.StopOptions().setPath(traceFile2));

    assertTrue(Files.exists(traceFile1));
    assertTrue(Files.exists(traceFile2));
    
    TraceViewerPage.showTraceViewer(browserType, traceFile1, traceViewer -> {
      assertThat(traceViewer.actionTitles()).hasText(new Pattern[] {
        Pattern.compile("Navigate.*/empty.html"),
        Pattern.compile("Set content"),
        Pattern.compile("Click")
      });
    });
    
    TraceViewerPage.showTraceViewer(browserType, traceFile2, traceViewer -> {
      assertThat(traceViewer.actionTitles()).hasText(new Pattern[] {
        Pattern.compile("Double click"),
        Pattern.compile("Close")
      });
    });
  }

  @PlaywrightTest
  void shouldWorkWithMultipleChunks(Page page, BrowserContext context, BrowserType browserType, Server server, @TempDir Path tempDir) throws Exception {
    context.tracing().start(new Tracing.StartOptions().setScreenshots(true).setSnapshots(true));
    page.navigate(server.PREFIX + "/frames/frame.html");

    context.tracing().startChunk();
    page.setContent("<button>Click</button>");
    page.click("'Click'");
    Path traceFile1 = tempDir.resolve("trace1.zip");
    context.tracing().stopChunk(new Tracing.StopChunkOptions().setPath(traceFile1));

    context.tracing().startChunk();
    page.hover("'Click'");
    Path traceFile2 = tempDir.resolve("trace2.zip");
    context.tracing().stopChunk(new Tracing.StopChunkOptions().setPath(traceFile2));

    assertTrue(Files.exists(traceFile1));
    assertTrue(Files.exists(traceFile2));
    
    TraceViewerPage.showTraceViewer(browserType, traceFile1, traceViewer -> {
      assertThat(traceViewer.actionTitles()).hasText(new Pattern[] {
        Pattern.compile("Set content"),
        Pattern.compile("Click")
      });
      traceViewer.selectSnapshot("After");
      FrameLocator frame = traceViewer.snapshotFrame("Set content", 0, false);
      assertThat(frame.locator("button")).hasText("Click");
    });
    
    TraceViewerPage.showTraceViewer(browserType, traceFile2, traceViewer -> {
      assertThat(traceViewer.actionTitles()).containsText(new String[] {"Hover"});
      FrameLocator frame = traceViewer.snapshotFrame("Hover", 0, false);
      assertThat(frame.locator("button")).hasText("Click");
    });
  }

  private void myMethodOuter(Page page) {
    myMethodInner(page);
  }

  private void myMethodInner(Page page) {
    page.getByText("Click").click();
  }

  @PlaywrightTest
  void shouldNotFailWhenSourcesSetExplicitlyToFalse(BrowserContext context) throws IOException {
    Assumptions.assumeTrue(System.getenv("PLAYWRIGHT_JAVA_SRC") == null, "PLAYWRIGHT_JAVA_SRC must not be set for this test");
    context.tracing().start(new Tracing.StartOptions().setSources(false));
  }

  @PlaywrightTest
  void shouldRespectTracesDirAndName(BrowserType browserType, Server server, @TempDir Path tempDir) throws Exception {
    Path tracesDir = tempDir.resolve("trace-dir");
    BrowserType.LaunchOptions options = Env.launchOptions();
    options.setTracesDir(tracesDir);
    try (Browser browser = browserType.launch(options)) {
      BrowserContext context = browser.newContext();
      Page page = context.newPage();

      context.tracing().start(new Tracing.StartOptions().setName("name1").setSnapshots(true));
      page.navigate(server.PREFIX + "/one-style.html");
      context.tracing().stopChunk(new Tracing.StopChunkOptions().setPath(tempDir.resolve("trace1.zip")));
      assertTrue(Files.exists(tracesDir.resolve("name1.trace")));
      assertTrue(Files.exists(tracesDir.resolve("name1.network")));

      context.tracing().startChunk(new Tracing.StartChunkOptions().setName("name2"));
      page.navigate(server.PREFIX + "/har.html");
      context.tracing().stop(new Tracing.StopOptions().setPath(tempDir.resolve("trace2.zip")));
      assertTrue(Files.exists(tracesDir.resolve("name2.trace")));
      assertTrue(Files.exists(tracesDir.resolve("name2.network")));
      
      TraceViewerPage.showTraceViewer(browserType, tempDir.resolve("trace1.zip"), traceViewer -> {
        assertThat(traceViewer.actionTitles()).hasText(new Pattern[] {
          Pattern.compile("Navigate.*/one-style.html")
        });
        FrameLocator frame = traceViewer.snapshotFrame("Navigate", 0, false);
        assertThat(frame.locator("body")).hasCSS("background-color", "rgb(255, 192, 203)");
        assertThat(frame.locator("body")).hasText("hello, world!");
      });
      
      TraceViewerPage.showTraceViewer(browserType, tempDir.resolve("trace2.zip"), traceViewer -> {
        assertThat(traceViewer.actionTitles()).hasText(new Pattern[] {
          Pattern.compile("Navigate.*/har.html")
        });
        FrameLocator frame = traceViewer.snapshotFrame("Navigate", 0, false);
        assertThat(frame.locator("body")).hasCSS("background-color", "rgb(255, 192, 203)");
        assertThat(frame.locator("body")).hasText("hello, world!");
      });
    }
  }

  @PlaywrightTest
  void traceGroupGroupEnd(Page page, BrowserContext context, BrowserType browserType, @TempDir Path tempDir) throws Exception {
    context.tracing().start(new Tracing.StartOptions());
    context.tracing().group("outer group");
    page.navigate("data:text/html,<!DOCTYPE html><body><div>Hello world</div></body>");
    context.tracing().group("inner group 1", new Tracing.GroupOptions().setLocation(new Location("foo.java").setLine(17).setColumn(1)));
    page.locator("body").click();
    context.tracing().groupEnd();
    context.tracing().group("inner group 2");
    assertTrue(page.locator("text=Hello").isVisible());
    context.tracing().groupEnd();
    context.tracing().groupEnd();

    Path traceFile1 = tempDir.resolve("trace1.zip");
    context.tracing().stop(new Tracing.StopOptions().setPath(traceFile1));

    TraceViewerPage.showTraceViewer(browserType, traceFile1, traceViewer -> {
      traceViewer.expandAction("inner group 1");
      assertThat(traceViewer.actionTitles()).hasText(new Pattern[] {
        Pattern.compile("outer group"),
        Pattern.compile("Navigate.*data:"),
        Pattern.compile("inner group 1"),
        Pattern.compile("Click"),
        Pattern.compile("inner group 2"),
      });
    });
  }

  @PlaywrightTest
  void shouldTraceVariousAPIs(Page page, BrowserContext context, BrowserType browserType, @TempDir Path tempDir) throws Exception {
    context.tracing().start(new Tracing.StartOptions());

    page.clock().install();

    page.setContent("<input type='text' />");
    page.locator("input").click(new Locator.ClickOptions().setButton(MouseButton.RIGHT));
    page.getByRole(AriaRole.TEXTBOX).click();
    page.keyboard().type("Hello world this is a very long string what happens when it overflows?");
    page.keyboard().press("Control+c");
    page.keyboard().down("Shift");
    page.keyboard().insertText("Hello world");
    page.keyboard().up("Shift");
    page.mouse().move(0, 0);
    page.mouse().down();
    page.mouse().move(100, 200);
    page.mouse().wheel(5, 7);
    page.mouse().up();
    page.clock().fastForward(1000);
    page.clock().fastForward("30:00");
    page.clock().pauseAt("2050-02-02");
    page.clock().runFor(10);
    page.clock().setFixedTime("2050-02-02");
    page.clock().setSystemTime("2050-02-02");

    page.clock().resume();

    page.locator("input").click(new Locator.ClickOptions().setButton(MouseButton.RIGHT));

    Path traceFile1 = tempDir.resolve("trace1.zip");
    context.tracing().stop(new Tracing.StopOptions().setPath(traceFile1));

    TraceViewerPage.showTraceViewer(browserType, traceFile1, traceViewer -> {
      assertThat(traceViewer.actionTitles()).hasText(new Pattern[] {
        Pattern.compile("Install clock"),
        Pattern.compile("Set content"),
        Pattern.compile("Click"),
        Pattern.compile("Click"),
        Pattern.compile("Type"),
        Pattern.compile("Press"),
        Pattern.compile("Key down"),
        Pattern.compile("Insert"),
        Pattern.compile("Key up"),
        Pattern.compile("Mouse move"),
        Pattern.compile("Mouse down"),
        Pattern.compile("Mouse move"),
        Pattern.compile("Mouse wheel"),
        Pattern.compile("Mouse up"),
        Pattern.compile("Fast forward clock"),
        Pattern.compile("Fast forward clock"),
        Pattern.compile("Pause clock"),
        Pattern.compile("Run clock"),
        Pattern.compile("Set fixed time"),
        Pattern.compile("Set system time"),
        Pattern.compile("Resume clock"),
        Pattern.compile("Click")
      });
    });
  }

  @PlaywrightTest
  public void shouldNotRecordNetworkActions(Page page, BrowserContext context, BrowserType browserType, Server server, @TempDir Path tempDir) throws Exception {
    context.tracing().start(new Tracing.StartOptions());

    page.onRequest(request -> {
      request.allHeaders();
    });
    page.onResponse(response -> {
      response.text();
    });
    page.navigate(server.EMPTY_PAGE);

    Path traceFile1 = tempDir.resolve("trace1.zip");
    context.tracing().stop(new Tracing.StopOptions().setPath(traceFile1));

    TraceViewerPage.showTraceViewer(browserType, traceFile1, traceViewer -> {
      assertThat(traceViewer.actionTitles()).hasText(new Pattern[] {
        Pattern.compile("Navigate.*/empty.html")
      });
    });
  }

  @PlaywrightTest
  public void shouldShowWaitForLoadState(Page page, BrowserContext context, BrowserType browserType, Server server, @TempDir Path tempDir) throws Exception {
    // https://github.com/microsoft/playwright/issues/37297

    context.tracing().start(new Tracing.StartOptions());

    page.navigate(server.EMPTY_PAGE);
    page.waitForLoadState();

    Path traceFile1 = tempDir.resolve("trace1.zip");
    context.tracing().stop(new Tracing.StopOptions().setPath(traceFile1));

    TraceViewerPage.showTraceViewer(browserType, traceFile1, traceViewer -> {
      assertThat(traceViewer.actionTitles()).hasText(new Pattern[] {
        Pattern.compile("Navigate.*/empty.html"),
        Pattern.compile("Wait for load state \"load\""),
      });
    });
  }

  @PlaywrightTest
  public void shouldShowWaitForEventAndNavigation(Page page, BrowserContext context, BrowserType browserType, Server server, @TempDir Path tempDir) throws Exception {
    context.tracing().start(new Tracing.StartOptions());

    page.navigate(server.EMPTY_PAGE);
    page.waitForConsoleMessage(() -> page.evaluate("() => console.log('hello')"));
    page.waitForNavigation(() -> page.evaluate("() => window.location.href = '/one-style.html'"));

    Path traceFile = tempDir.resolve("trace.zip");
    context.tracing().stop(new Tracing.StopOptions().setPath(traceFile));

    TraceViewerPage.showTraceViewer(browserType, traceFile, traceViewer -> {
      assertThat(traceViewer.actionTitles()).hasText(new Pattern[] {
        Pattern.compile("Navigate.*/empty.html"),
        Pattern.compile("Wait for event \"console\""),
        Pattern.compile("Evaluate"),
        Pattern.compile("Wait for navigation"),
        Pattern.compile("Evaluate"),
      });
    });
  }

  @PlaywrightTest
  void shouldRecoverTracingAfterAFailedStop(Page page, BrowserContext context, Server server, @TempDir Path tempDir) throws Exception {
    // https://github.com/microsoft/playwright/issues/42423
    context.tracing().start();
    // Saving fails: a parent of the destination is a file, not a directory.
    Path blocker = tempDir.resolve("blocker");
    Files.write(blocker, new byte[0]);
    assertThrows(PlaywrightException.class, () -> context.tracing().stop(
      new Tracing.StopOptions().setPath(blocker.resolve("trace1.zip"))));

    // The failed stop must not wedge tracing for the rest of the context lifetime.
    context.tracing().start();
    page.navigate(server.PREFIX + "/input/button.html");
    page.click("button");
    Path trace = tempDir.resolve("trace2.zip");
    context.tracing().stop(new Tracing.StopOptions().setPath(trace));

    List<JsonObject> events = traceEvents(Utils.parseZip(trace));
    assertEquals("context-options", events.get(0).get("type").getAsString());
    assertTrue(events.stream().anyMatch(e -> "before".equals(e.get("type").getAsString())
      && "click".equals(e.get("method").getAsString())));
  }

  // Clicks a button while tracing and checks that before/action/after artifacts of the given type were recorded.
  private void checkClickArtifacts(Page page, BrowserContext context, Server server, Path tempDir, String eventType, String dir, String extension, Consumer<byte[]> checkContent) throws Exception {
    page.navigate(server.PREFIX + "/input/button.html");
    page.click("button");
    Path trace = tempDir.resolve("trace.zip");
    context.tracing().stop(new Tracing.StopOptions().setPath(trace));

    Map<String, byte[]> resources = Utils.parseZip(trace);
    List<JsonObject> events = traceEvents(resources);
    String clickCallId = findCallId(events, "click");
    List<JsonObject> artifacts = events.stream().filter(e -> eventType.equals(e.get("type").getAsString())
      && clickCallId.equals(e.get("callId").getAsString())).collect(Collectors.toList());
    assertEquals(asList("before", "action", "after"),
      artifacts.stream().map(e -> e.get("phase").getAsString()).collect(Collectors.toList()));
    for (JsonObject artifact : artifacts) {
      String file = artifact.get("file").getAsString();
      assertEquals(dir + clickCallId + "-" + artifact.get("phase").getAsString() + extension, file);
      assertTrue(resources.containsKey(file), file);
      checkContent.accept(resources.get(file));
    }
  }

  private static List<JsonObject> traceEvents(Map<String, byte[]> resources) {
    List<JsonObject> events = new ArrayList<>();
    for (Map.Entry<String, byte[]> entry : resources.entrySet()) {
      if (!entry.getKey().endsWith(".trace")) {
        continue;
      }
      for (String line : new String(entry.getValue(), StandardCharsets.UTF_8).split("\n")) {
        if (!line.trim().isEmpty()) {
          events.add(JsonParser.parseString(line).getAsJsonObject());
        }
      }
    }
    return events;
  }

  private static String findCallId(List<JsonObject> events, String method) {
    return events.stream().filter(e -> "before".equals(e.get("type").getAsString())
      && method.equals(e.get("method").getAsString())).findFirst().get().get("callId").getAsString();
  }
}
