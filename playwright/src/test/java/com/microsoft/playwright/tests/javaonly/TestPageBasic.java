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
import org.junit.jupiter.api.Tag;

import java.util.ArrayList;
import java.util.List;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.*;

@Tag("smoke")
public class TestPageBasic {

  @PlaywrightTest
  void shouldRejectAllPromisesWhenPageIsClosed(BrowserContext context) {
    Page newPage = context.newPage();
    newPage.close();
    PlaywrightException e = assertThrows(PlaywrightException.class, () -> {
      newPage.evaluate("() => new Promise(r => {})");
    });
    assertTrue(e.getMessage().contains("Target page, context or browser has been closed"), e.getMessage());
  }

  @PlaywrightTest
  void shouldNotRunBeforeunloadByDefault(BrowserContext context, Server server) {
    Page newPage = context.newPage();
    newPage.navigate(server.PREFIX + "/beforeunload.html");
    // We have to interact with a page so that "beforeunload" handlers
    // fire.
    newPage.click("body");
    boolean[] didShowDialog = {false};
    newPage.onDialog(dialog -> didShowDialog[0] = true);
    newPage.close();
    assertFalse(didShowDialog[0]);
  }

  @PlaywrightTest
  void shouldBeCallableTwice(BrowserContext context) {
    Page newPage = context.newPage();
    newPage.close();
    newPage.close();
    newPage.close();
  }

  // TODO: not supported in sync api
  void asyncStacksShouldWork() {
  }

  // TODO: downloads
  void shouldFailWithErrorUponDisconnect() {
  }

  @PlaywrightTest
  void shouldWaitForCondition(Page page) {
    List<String> messages = new ArrayList<>();
    page.onConsoleMessage(m -> messages.add(m.text()));
    page.evaluate("setTimeout(() => {\n" +
      "  console.log('foo');\n" +
      "  console.log('bar');\n" +
      "}, 100);");
    page.waitForCondition(() -> messages.size() > 1);
    assertEquals(asList("foo", "bar"), messages);
  }

  @PlaywrightTest
  void waitForConditionTimeout(Page page) {
    PlaywrightException e = assertThrows(PlaywrightException.class,
      () -> page.waitForCondition(() -> false, new Page.WaitForConditionOptions().setTimeout(100)));
    assertTrue(e.getMessage().contains("Timeout"), e.getMessage());
  }
  @PlaywrightTest
  void waitForConditionPageClosed(Page page) {
    PlaywrightException e = assertThrows(PlaywrightException.class,
      () -> page.waitForCondition(() -> {
        page.close();
        return false;
      }));
    assertTrue(e.getMessage().contains("Target page, context or browser has been closed"), e.getMessage());
  }

  @PlaywrightTest
  void shouldPropagateCloseReasonToPendingActions(BrowserContext context) {
    Page page = context.newPage();
    PlaywrightException e = assertThrows(PlaywrightException.class, () -> page.waitForPopup(() -> {
      page.close(new Page.CloseOptions().setReason("The reason."));
    }));
    assertTrue(e.getMessage().contains("The reason."), e.getMessage());
  }

  @PlaywrightTest
  void shouldProhibitNullListeners(BrowserContext context) {
    Page newPage = context.newPage();

    PlaywrightException e = assertThrows(PlaywrightException.class, () -> newPage.onClose(null));

    assertTrue(e.getMessage().contains("Can't add a null listener"));
  }

  @PlaywrightTest
  // Not a @Fixme with a timeout: the paused call would keep reading the connection of the worker while the teardown uses it.
  @Disabled("driver: with PWTEST_UNDER_TEST=1 the bundled driver pauses on page.pause() in headless mode until the inspector resumes, upstream 1.65 only pauses with the debugger enabled")
  void pagePauseShouldNotThrow(Page page) {
    page.pause();
  }

}
