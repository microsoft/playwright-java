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
import com.microsoft.playwright.fixtures.Env;
import com.microsoft.playwright.fixtures.PlaywrightTest;
import com.microsoft.playwright.options.ScreenshotScale;
import com.microsoft.playwright.options.ScreenshotType;
import org.junit.jupiter.api.io.TempDir;
import org.opentest4j.AssertionFailedError;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static com.microsoft.playwright.fixtures.BrowserName.CHROMIUM;
import static com.microsoft.playwright.fixtures.BrowserName.WEBKIT;
import static com.microsoft.playwright.options.ScreenshotAnimations.DISABLED;
import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;

// TODO: suite.skip(browserName === "firefox" && headed");
public class TestPageScreenshot {
  private static void assertWebp(byte[] screenshot) {
    // WebP magic: "RIFF" at offset 0, "WEBP" at offset 8.
    assertTrue(screenshot.length > 12);
    assertEquals("RIFF", new String(screenshot, 0, 4, java.nio.charset.StandardCharsets.US_ASCII));
    assertEquals("WEBP", new String(screenshot, 8, 4, java.nio.charset.StandardCharsets.US_ASCII));
  }

  @PlaywrightTest
  void shouldProduceAValidWebpScreenshot(Page page, Server server) {
    page.setViewportSize(300, 300);
    page.navigate(server.EMPTY_PAGE);
    byte[] screenshot = page.screenshot(new Page.ScreenshotOptions().setType(ScreenshotType.WEBP));
    assertWebp(screenshot);
  }

  @PlaywrightTest
  void pathOptionShouldDetectWebp(Page page, Server server, @TempDir Path tmpDir) throws IOException {
    page.setViewportSize(300, 300);
    page.navigate(server.EMPTY_PAGE);
    Path outputPath = tmpDir.resolve("screenshot.webp");
    byte[] screenshot = page.screenshot(new Page.ScreenshotOptions().setPath(outputPath));
    assertWebp(screenshot);
    assertWebp(Files.readAllBytes(outputPath));
  }

  static private void rafraf(Page page) {
    // Do a double raf since single raf does not
    // actually guarantee a new animation frame.
    page.evaluate("() => new Promise(x => {\n" +
      "      requestAnimationFrame(() => requestAnimationFrame(x));\n" +
      "  })");
  }

  @PlaywrightTest
  void shouldResumeInfiniteAnimations(Page page, Server server) {
    page.navigate(server.PREFIX + "/rotate-z.html");
    page.screenshot(new Page.ScreenshotOptions().setAnimations(DISABLED));
    byte[] buffer1 = page.screenshot();
    rafraf(page);
    byte[] buffer2 = page.screenshot();
    assertThrows(AssertionFailedError.class, () -> assertArrayEquals(buffer1, buffer2));
  }

  @PlaywrightTest
  void shouldNotCaptureInfiniteWebAnimations(Page page, Server server) {
    page.navigate(server.PREFIX + "/web-animation.html");
    Locator div = page.locator("div");
    byte[] screenshot = div.screenshot(new Locator.ScreenshotOptions().setAnimations(DISABLED));
    for (int i = 0; i < 10; ++i) {
      rafraf(page);
      byte[] newScreenshot = div.screenshot(new Locator.ScreenshotOptions().setAnimations(DISABLED));
      assertArrayEquals(screenshot, newScreenshot);
    }
    // Should resume infinite web animation.
    byte[] buffer1 = page.screenshot();
    rafraf(page);
    byte[] buffer2 = page.screenshot();
    assertThrows(AssertionFailedError.class, () -> assertArrayEquals(buffer1, buffer2));
  }

  @PlaywrightTest
  void maskShouldWorkForLocator(Page page, Server server) {
    page.navigate(server.PREFIX + "/grid.html");
    Locator locatorToScreenshot = page.locator("div").first();
    byte[] screenshot = locatorToScreenshot.screenshot(new Locator.ScreenshotOptions()
      .setMask(asList(page.locator("img"))));
    // TODO: toMatchSnapshot is not present in java, so we only checks that masked screenshot is different.
    byte[] originalScreenshot = locatorToScreenshot.screenshot();
    assertThrows(AssertionFailedError.class, () -> assertArrayEquals(screenshot, originalScreenshot));
  }

  @PlaywrightTest
  void shouldWorkWithDeviceScaleFactorAndScaleDevice(Browser browser, Server server) {
    BrowserContext context = browser.newContext(new Browser.NewContextOptions()
      .setViewportSize(320, 480).setDeviceScaleFactor(2));
    Page page = context.newPage();
    page.navigate(server.PREFIX + "/grid.html");
    byte[] screenshot = page.screenshot(new Page.ScreenshotOptions().setScale(ScreenshotScale.DEVICE));
    assertNotNull(screenshot);
    // TODO:
    // expect(screenshot).toMatchSnapshot("screenshot-device-scale-factor-device-size.png");
  }

  static boolean isScreenshotTestDisabled(BrowserName browserName) {
    if (browserName == WEBKIT || browserName == CHROMIUM) {
      // Array lengths differ.
      return true;
    }
    if (Env.channel() != null) {
      // Stable builds may have different expectations.
      return true;
    }
    return false;
  }

  private byte[] expectedScreenshot(BrowserType browserType, String name) throws IOException {
    Path path = Paths.get("src/test/resources/expectations");
    return Files.readAllBytes(path.resolve(name + "-" + browserType.name() + ".png"));
  }

  @PlaywrightTest
  void pathOptionShouldThrowForUnsupportedExtension(Page page, @TempDir Path tmpDir) {
    PlaywrightException e = assertThrows(PlaywrightException.class,
      () -> page.screenshot(new Page.ScreenshotOptions().setPath(tmpDir.resolve("screenshot.txt"))));
    assertTrue(e.getMessage().contains("path: unsupported mime type \"text/plain\""), e.getMessage());
    e = assertThrows(PlaywrightException.class,
      () -> page.locator("body").screenshot(new Locator.ScreenshotOptions().setPath(tmpDir.resolve("screenshot.txt"))));
    assertTrue(e.getMessage().contains("path: unsupported mime type \"text/plain\""), e.getMessage());
  }
}
